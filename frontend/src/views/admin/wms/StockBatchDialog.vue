<template>
  <el-dialog :model-value="true" :title="title" width="min(900px, 95vw)"
    :close-on-click-modal="false" :close-on-press-escape="!working" :show-close="!working"
    @opened="scanner?.focus()" @update:model-value="onVisibilityChange">
    <div class="batch-workbench">
      <form class="batch-scan" @submit.prevent="addParcel">
        <input ref="scanner" v-model.trim="trackingNo" class="input-field" aria-label="扫描或输入快递单号"
          placeholder="扫描或输入快递单号" maxlength="64" autocomplete="off" />
        <button class="outlined" :disabled="working || !trackingNo">加入清单</button>
      </form>
      <p v-if="error" class="text-error" role="alert">{{ error }}</p>
      <p v-else class="text-on-surface-variant" role="status">{{ feedback }}</p>
      <div class="batch-scroll">
        <table class="admin-record-table">
          <thead><tr><th>快递单号</th><th>客户</th><th>库位</th><th>操作</th></tr></thead>
          <tbody>
            <tr v-for="row in rows" :key="row.id">
              <td><AdminTableText :text="row.trackingNo" /></td>
              <td>{{ row.userId === 0 ? '无人认领' : row.customerName || '—' }}</td>
              <td>{{ row.shelfNo || '—' }}</td>
              <td><button class="admin-table-action" type="button" :disabled="working" @click="remove(row.id)">移除</button></td>
            </tr>
            <tr v-if="!rows.length"><td colspan="4">请扫描快递单号加入包裹</td></tr>
          </tbody>
        </table>
      </div>
      <form class="space-y-3" @submit.prevent="submit">
        <label v-if="mode === 'REMOVE'" class="block">下架去向或原因
          <input v-model.trim="reason" class="input-field mt-1 w-full" maxlength="255" required />
        </label>
        <p v-if="mode === 'PICK'">同一客户、同一仓库的至少 2 件小包裹，合成 1 个大包裹。</p>
        <div class="batch-footer">
          <span>已加入 {{ rows.length }} 件</span>
          <div class="flex gap-2">
            <button type="button" class="outlined" :disabled="working" @click="emit('close')">取消</button>
            <button type="submit" class="primary" :disabled="working || rows.length < (mode === 'PICK' ? 2 : 1)">
              {{ mode === 'REMOVE' ? '整批下架' : mode === 'PICK' ? '填写打包申请' : '分配目标库位' }}
            </button>
          </div>
        </div>
      </form>
    </div>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
import AdminTableText from '@/components/admin/AdminTableText.vue'
import { adminOpsApi } from '@/api/adminOps'

export interface BatchStockParcel {
  id: number
  trackingNo: string
  userId?: number
  customerName?: string
  warehouseCode?: string
  shelfNo?: string
  status?: number
  isAbnormal?: number
}

const props = defineProps<{
  mode: 'REMOVE' | 'PICK' | 'MOVE'
  warehouse: string
  initial: BatchStockParcel[]
}>()
const emit = defineEmits<{
  close: []
  removed: [count: number]
  proceed: [rows: BatchStockParcel[]]
}>()
const title = computed(() => ({ REMOVE: '批量下架', PICK: '批量拣货', MOVE: '批量转移' })[props.mode])
const rows = ref<BatchStockParcel[]>([])
const trackingNo = ref('')
const scanner = ref<HTMLInputElement>()
const reason = ref('')
const working = ref(false)
const error = ref('')
const feedback = ref('可继续扫码添加包裹')

function onVisibilityChange(visible: boolean) {
  if (!visible && !working.value) emit('close')
}

function addRow(row: BatchStockParcel) {
  if (row.status !== 20) throw new Error('该包裹当前不在库')
  if (row.warehouseCode !== props.warehouse) throw new Error('该包裹不在当前仓库')
  if (rows.value.some(item => item.id === row.id)) throw new Error('该包裹已在清单里')
  if (rows.value.length >= 100) throw new Error('每批最多处理 100 件包裹')
  if (props.mode === 'PICK') {
    if (!row.userId || row.isAbnormal === 1) throw new Error('无人认领或问题件无法拣货')
    if (rows.value.length && row.userId !== rows.value[0]?.userId) throw new Error('请为同一客户选择包裹')
  }
  rows.value.push(row)
}

onMounted(() => {
  const rejected: string[] = []
  for (const row of props.initial) {
    try { addRow(row) } catch (cause) {
      rejected.push(row.trackingNo + '：' + (cause instanceof Error ? cause.message : '无法加入'))
    }
  }
  if (rejected.length) error.value = '未加入 ' + rejected.join('；')
  if (rows.value.length) feedback.value = '已带入勾选的包裹，可继续扫码添加'
})

async function addParcel() {
  const code = trackingNo.value
  if (!code || working.value) return
  error.value = ''
  working.value = true
  try {
    const { data } = await adminOpsApi.locateStock(code)
    addRow(data)
    feedback.value = '已加入 ' + data.trackingNo
    trackingNo.value = ''
  } catch (cause) {
    error.value = cause instanceof Error ? cause.message : '未能加入，请核对快递单号'
  } finally {
    working.value = false
    await nextTick()
    scanner.value?.select()
  }
}

function remove(id: number) {
  rows.value = rows.value.filter(row => row.id !== id)
}

async function submit() {
  if (working.value || rows.value.length < (props.mode === 'PICK' ? 2 : 1)) return
  if (props.mode !== 'REMOVE') { emit('proceed', [...rows.value]); return }
  if (!reason.value) return
  working.value = true
  error.value = ''
  try {
    await adminOpsApi.applyStockAction({
      action: 'REMOVE', packages: rows.value.map(({ id }) => ({ id })), reason: reason.value,
    })
    emit('removed', rows.value.length)
  } catch (cause) {
    error.value = cause instanceof Error ? cause.message : '下架失败，请核对包裹状态'
  } finally {
    working.value = false
  }
}
</script>

<style scoped>
.batch-workbench { display: grid; gap: .75rem; }
.batch-scan { display: grid; grid-template-columns: minmax(0, 1fr) auto; gap: .5rem; }
.batch-scroll { max-height: 42dvh; overflow: auto; border: 1px solid #dce4ec; border-radius: .55rem; }
.batch-scroll th { position: sticky; top: 0; background: #edf2f7; }
.batch-scroll td { padding: .625rem .875rem; }
.batch-footer { display: flex; justify-content: space-between; align-items: center; gap: .5rem; flex-wrap: wrap; padding-top: .75rem; border-top: 1px solid #dce4ec; }
.outlined, .primary { min-height: 2rem; border: 1px solid #005bbf; border-radius: .45rem; padding: .25rem .65rem; color: #005bbf; }
.primary { color: white; background: #005bbf; }
button:disabled { opacity: .5; }
</style>
