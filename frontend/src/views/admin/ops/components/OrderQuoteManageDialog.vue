<template>
  <el-dialog :model-value="visible" width="1000px" @close="emit('update:visible', false)" destroy-on-close>
    <template #header>
      <span class="font-bold">报价管理（P2）：{{ detail?.orderNo || '-' }}</span>
    </template>
    <div class="space-y-3">
      <div class="flex items-center justify-between">
        <p class="text-sm font-bold">自定义费用维护</p>
        <div class="flex gap-2">
          <el-button size="small" @click="addCustomFee">新增费用</el-button>
          <el-button size="small" @click="exportFees">导出费用</el-button>
        </div>
      </div>
      <div v-for="(f, i) in form.customFees" :key="i" class="grid grid-cols-6 gap-2">
        <el-input v-model="f.feeName" placeholder="名称" />
        <el-input v-model="f.feeNameEn" placeholder="英文名称" />
        <el-input-number v-model="f.amount" :min="0" :precision="2" placeholder="费用" />
        <el-input v-model="f.feeType" placeholder="类型" />
        <el-input v-model="f.remark" placeholder="备注" />
        <el-button type="danger" plain @click="removeCustomFee(i)">删除</el-button>
      </div>
    </div>
    <template #footer>
      <el-button @click="emit('update:visible', false)">关闭</el-button>
      <el-button type="primary" @click="saveAsQuote">保存到报价</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { adminOpsApi } from '@/api/adminOps'

const props = defineProps<{ visible: boolean; orderId?: number }>()
const emit = defineEmits<{ (e: 'update:visible', v: boolean): void; (e: 'done'): void }>()
const detail = ref<any>(null)
const form = ref<any>({ customFees: [] })

watch(() => props.visible, async (v) => {
  if (v && props.orderId) {
    const res = await adminOpsApi.orderQuoteDetail(props.orderId)
    detail.value = res.data
    form.value.customFees = (res.data?.fees || []).map((f: any) => ({
      feeType: f.feeType || 'CUSTOM',
      feeName: f.feeName || '',
      feeNameEn: f.feeNameEn || '',
      amount: Number(f.amount || 0),
      remark: f.remark || '',
    }))
  }
})

function addCustomFee() {
  form.value.customFees.push({ feeType: 'CUSTOM', feeName: '', feeNameEn: '', amount: 0, remark: '' })
}
function removeCustomFee(i: number | string) {
  form.value.customFees.splice(Number(i), 1)
}

function exportFees() {
  const rows = (form.value.customFees || []).map((f: any) => [detail.value?.orderNo || '', f.feeType || '', f.feeName || '', f.feeNameEn || '', f.amount || 0, f.remark || ''])
  const header = ['订单号', '费用类型', '费用名称', '英文名称', '金额', '备注']
  const csv = [header.join(','), ...rows.map((r: any[]) => r.map(v => `"${String(v ?? '').replace(/"/g, '""')}"`).join(','))].join('\n')
  const blob = new Blob(['\uFEFF' + csv], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `quote-fees-${Date.now()}.csv`
  a.click()
  URL.revokeObjectURL(url)
}

async function saveAsQuote() {
  if (!props.orderId) return
  const base = await adminOpsApi.orderQuoteDetail(props.orderId)
  await adminOpsApi.orderQuoteConfirm(props.orderId, {
    remoteFee: base.data?.remoteFee || 0,
    overweightFee: base.data?.overweightFee || 0,
    oversizeFee: base.data?.oversizeFee || 0,
    extraFee: base.data?.extraFee || 0,
    storageFee: base.data?.storageFee || 0,
    inspectionFee: base.data?.inspectionFee || 0,
    quoteRemark: base.data?.quoteRemark || '',
    customFees: form.value.customFees || [],
  })
  ElMessage.success('报价管理内容已保存')
  emit('done')
  emit('update:visible', false)
}
</script>
