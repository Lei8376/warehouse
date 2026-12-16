<template>
  <div class="admin-table-card">
    <div class="admin-table-scroll" ref="tableScroll">
      <table class="admin-record-table">
        <colgroup><col style="width: 28%" /><col style="width: 17%" /><col style="width: 20%" /><col /><col style="width: 8rem" /></colgroup>
        <thead><tr><th>快递单号</th><th>客户姓名</th><th>处理进度</th><th>{{ queue === 'RETURNED' ? '退货发货单号' : queue === 'RESTOCK' || queue === 'HISTORY' ? '成品箱号 / 回库单号' : '退货收件信息' }}</th><th>{{ queue === 'RETURNED' ? '寄出时间' : '操作' }}</th></tr></thead>
        <tbody>
          <tr v-if="loading"><td colspan="5">读取中…</td></tr>
          <tr v-else-if="loadError || !rows.length"><td colspan="5">{{ loadError || '暂无记录' }}</td></tr>
          <tr v-for="row in rows" v-else :key="row.id" data-detail :class="{ 'is-selected': detailOpen && detail?.id === row.id }" @click="showDetail(row)">
            <td><AdminTableText class="font-mono font-bold" :text="row.trackingNo" clickable @activate="showDetail(row)" /></td>
            <td><AdminTableText :text="row.customerName" /></td>
            <td><AdminTableText :text="summary(row)" /></td>
            <td v-if="queue === 'RETURNED'"><AdminTableText :text="row.returnTrackingNo" /></td>
            <td v-else-if="queue === 'RESTOCK' || queue === 'HISTORY'"><AdminTableText :text="[row.boxNo, row.repackNo].filter(Boolean).join(' / ')" /></td>
            <td v-else><AdminTableText :text="[row.recipient, row.phone, row.address].filter(Boolean).join(' · ')" /></td>
            <td v-if="queue === 'RETURNED'"><AdminTableText :text="formatDate(row.completedAt)" /></td>
            <td v-else>
              <button v-if="actionFor(row)"  type="button" class="admin-table-action" @click.stop="start(row)">{{ titles[actionFor(row)!] }}</button>
              <button v-if="row.status === 'RESTOCKED' && row.repackNo" type="button" class="admin-table-action" @click.stop="printLabel(row.id)">打印回库标签</button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <AdminListPager v-model:size="size" :page="page" :total="total" label="退货与回库分页"
      :disabled="loading || saving" @change="load" />
  </div>

  <AdminRecordDrawer v-model="detailOpen" title="退货与回库详情" :fields="detailFields" :rows="rows" :current="detail" @select="showDetail">
    <RecordPhotos v-if="detail?.parcelId" :key="'photo-'+detail?.parcelId" kind="parcel" :id="detail?.parcelId" :number="detail.trackingNo" weights />
    <RecordHistory v-if="detail?.parcelId" :key="detail.parcelId" kind="parcel" :id="detail.parcelId" />
  </AdminRecordDrawer>

  <el-dialog v-model="open" :title="titles[action]" width="min(520px, 95vw)">
    <form class="space-y-3" @submit.prevent="submit">
      <p>{{ selected?.trackingNo }}<span v-if="selected?.boxNo"> · 成品箱 {{ selected.boxNo }}</span></p>
      <p v-if="selected?.stage === 'PACKED' && (action === 'SHIP' || action === 'RESTOCK')">请先按成品箱号核对并拆出本件，其他包裹按各自的处理单操作。</p>
      <label v-if="action === 'QUOTE' || action === 'RECEIVE'" class="block">
        {{ action === 'QUOTE' ? '退货运费（元）' : '确认实收（元）' }}
        <input v-model="form.amount" class="input-field w-full" type="number" min="0.01" step="0.01" required />
      </label>
      <p v-if="action === 'RECEIVE' && selected?.customerPaymentReference">客户提交的凭证号 {{ selected.customerPaymentReference }}</p>
      <label v-if="action === 'RECEIVE'" class="block">收款凭证号
        <input v-model.trim="form.reference" class="input-field w-full" required maxlength="100" />
      </label>
      <label v-if="action === 'SHIP' || action === 'RESTOCK'" class="block">
        {{ action === 'SHIP' ? '退货发货单号' : '扫描原单号或成品箱号' }}
        <input v-model.trim="form.trackingNo" class="input-field w-full" required maxlength="100" />
      </label>
      <p v-if="action === 'SHIP'">请在包裹实际寄出后确认。记录将移入退货历史。</p>
      <p v-if="action === 'RESTOCK'">确认回库后，系统会分配当前仓库的空闲库位。</p>
      <p v-if="error" role="alert" class="text-red-700">{{ error }}</p>
      <button class="btn-primary" type="submit" :disabled="saving">{{ action === 'SHIP' ? '确认发货' : '确认' }}</button>
    </form>
  </el-dialog>
</template>

<script setup lang="ts">
import RecordPhotos from '@/components/admin/RecordPhotos.vue'
import RecordHistory from '@/components/admin/RecordHistory.vue' 
import AdminListPager from '@/components/admin/AdminListPager.vue'
import AdminTableText from '@/components/admin/AdminTableText.vue'
import AdminRecordDrawer from '@/components/admin/AdminRecordDrawer.vue'
import { computed, reactive, ref, watch } from 'vue'
import QRCode from 'qrcode'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAuthStore } from '@/store/auth'
import { type WorkQueue, type ReturnListFilters, cancellationLabels, parcelCancellationApi } from '@/api/parcelCancellation'

const props = defineProps<{ queue: WorkQueue; warehouse: string; keyword: string; filters: ReturnListFilters; searchVersion: number; refreshVersion: number }>()
const titles = {
  QUOTE: '填写退货运费', RECEIVE: '确认到账', SHIP: '确认发货', RESTOCK: '扫码回库',
}
type Action = keyof typeof titles
const operations: Record<string, Action> = {
  AWAIT_REMOVAL: 'QUOTE', AWAIT_QUOTE: 'QUOTE', AWAIT_PAYMENT: 'RECEIVE',
  READY_TO_RETURN: 'SHIP', AWAIT_RESTOCK: 'RESTOCK',
}
interface Row {
  parcelId: number
  id: number
  trackingNo: string
  stage: string
  status: string
  action: string
  orderNo?: string
  customerName?: string
  removedAt?: string
  boxNo?: string
  recipient?: string
  phone?: string
  address?: string
  returnTrackingNo?: string
  repackNo?: string
  freight?: number
  customerPaymentReference?: string
  paymentReference?: string
  paidAt?: string
  completedAt?: string
  createdAt?: string
}

const auth = useAuthStore()
const rows = ref<Row[]>([])
const detailOpen = ref(false)
const detail = ref<Row>()
const detailFields = computed<[string, string | undefined][]>(() => {
  const row = detail.value
  if (!row) return []
  return [
    ['快递单号', row.trackingNo], ['集运单号', row.orderNo], ['成品箱号', row.boxNo],
    ['客户姓名', row.customerName], ['包裹阶段', cancellationLabels[row.stage]],
    ['处理进度', summary(row)], ['收件人', row.recipient], ['联系电话', row.phone], ['退货地址', row.address],
    ['退货运费', row.freight == null ? undefined : '¥' + row.freight],
    ['客户付款凭证', row.customerPaymentReference], ['收款凭证', row.paymentReference],
    ['确认到账', formatDate(row.paidAt)], ['退货发货单号', row.returnTrackingNo], ['回库单号', row.repackNo],
    ['申请时间', formatDate(row.createdAt)], ['下架时间', formatDate(row.removedAt)], ['完成时间', formatDate(row.completedAt)],
  ]
})
function formatDate(value?: string) {
  return value?.replace('T', ' ')
}
function summary(row: Row) {
  return (row.action === 'RETURN' ? '寄回' : '留仓') + ' · ' + (cancellationLabels[row.status] || row.status)
}
function showDetail(row: Row) {
  detail.value = row
  detailOpen.value = true
}

const selected = ref<Row>()
const action = ref<Action>('QUOTE')
const open = ref(false)
const loading = ref(false)
const saving = ref(false)
const loadError = ref('')
const error = ref('')
const form = reactive({ trackingNo: '', amount: '', reference: '' })
const page = ref(1)
const tableScroll = ref<HTMLDivElement>()
const size = defineModel<number>('size', { required: true })
watch(() => props.refreshVersion, () => load(page.value))
const total = ref(0)
let requestId = 0

function actionFor(row: Row) {
  const next = operations[row.status]
  return next === 'RECEIVE' && !auth.isAdmin ? undefined : next
}

function start(row: Row) {
  const next = actionFor(row)
  if (!next) return
  selected.value = row
  action.value = next
  Object.assign(form, { trackingNo: '', amount: row.freight ?? '', reference: row.customerPaymentReference || '' })
  error.value = ''
  open.value = true
}

async function load(current: number): Promise<void> {
  tableScroll.value?.scrollTo({ top: 0 })
  const version = ++requestId
  loading.value = true
  loadError.value = ''
  try {
    const { data } = await parcelCancellationApi.list(current, props.keyword, props.queue, props.warehouse, size.value, props.filters)
    if (requestId !== version) return
    const lastPage = Math.max(1, Math.ceil(data.total / size.value))
    if (current > lastPage) return await load(lastPage)
    rows.value = data.records
    total.value = data.total
    page.value = current
  } catch {
    if (requestId === version) loadError.value = '无法读取记录，请重新查询。'
  } finally {
    if (requestId === version) loading.value = false
  }
}

async function submit() {
  if (!selected.value || saving.value) return
  saving.value = true
  error.value = ''
  try {
    const { data: assignedSlot } = await parcelCancellationApi.operate(selected.value.id, {
      action: action.value, trackingNo: form.trackingNo, reference: form.reference,
      amount: form.amount === '' ? undefined : Number(form.amount),
    })
    open.value = false
    const placement = assignedSlot
      ? ElMessageBox.alert('请将包裹放入库位 ' + assignedSlot, '回库成功', { confirmButtonText: '确认' })
      : undefined
    if (!placement) ElMessage.success(action.value === 'SHIP' ? '已确认发货，记录已移入退货历史' : '已更新处理进度')
    await load(page.value)
    await placement?.catch(() => undefined)
  } catch (e) {
    error.value = e instanceof Error ? e.message : '提交失败，请重试'
  } finally {
    saving.value = false
  }
}

async function printLabel(id: number) {
  const printWindow = window.open('', '_blank', 'popup,width=380,height=240')
  if (!printWindow) {
    ElMessage.warning('浏览器拦截了打印窗口')
    return
  }
  printWindow.opener = null
  try {
    const { data: code } = await parcelCancellationApi.repackLabel(id)
    printWindow.document.title = '回库标签'
    const qr = printWindow.document.createElement('img')
    qr.alt = code
    qr.style.cssText = 'display:block;margin:auto;width:140px;height:140px'
    qr.src = await QRCode.toDataURL(code, { width: 240, margin: 2 })
    const label = printWindow.document.createElement('p')
    label.style.cssText = 'font:bold 28px monospace;text-align:center;margin:5px'
    label.textContent = code
    printWindow.document.body.append(qr, label)
    await qr.decode()
    printWindow.focus()
    printWindow.print()
  } catch (e) {
    printWindow.close()
    ElMessage.error(e instanceof Error ? e.message : '无法打印此标签')
  }
}

watch(() => props.searchVersion, () => load(1), { immediate: true })
</script>
