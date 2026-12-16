<template>
  <div class="warehouse-page warehouse-list">
    <WarehousePageHeader v-if="isPicking" title="拣货与合包" :busy="loading" @refresh="loadList" />
    <header v-else class="queue-heading">
      <h2 class="text-lg font-bold">{{ queueTitle }}</h2>
      <select v-model="warehouseFilter" class="admin-query-control" aria-label="筛选仓库" @change="changeOrderPage(1)">
        <option value="">全部仓库</option>
        <option v-for="item in station.activeWarehouses" :key="item.code" :value="item.code">{{ item.name || item.code }}</option>
      </select>
      <button type="button" class="admin-query-button ml-auto" :disabled="loading" @click="loadList">刷新</button>
    </header>

    <div v-if="handoff" role="status" class="mb-4 flex flex-wrap items-center gap-3 rounded-xl bg-primary/10 px-4 py-3 text-sm">
      <span>{{ handoff.orderNo }} · {{ handoff.message }}</span>
      <RouterLink :to="{ path: handoff.path, query: { orderNo: handoff.orderNo } }" class="font-bold text-primary hover:underline">{{ handoff.action }}</RouterLink>
    </div>

    <section v-if="isPicking" class="scan-strip picking-scan" aria-labelledby="pick-scan-label">
      <h2 id="pick-scan-label" class="whitespace-nowrap text-lg font-bold">扫码拣货</h2>
      <div class="scan-controls min-w-0">
        <TrackingScanInput ref="pickScanner" label="查找小包裹" placeholder="输入或扫描快递单号"
          :busy="pickVisible || locatingPick" :auto-lookup="canOpenScannedPick" @scan="openScannedPick" />
      </div>
      <div class="scan-feedback" :class="pickLocation?.shelfNo && pickLocation.current
        ? 'border-green-200 bg-green-100 text-green-900'
        : pickLocation || pickLookupMessage ? 'border-amber-200 bg-amber-50 text-amber-950' : 'border-surface-container-high bg-surface-container-low'"
        role="status" aria-live="polite">
        <div class="min-w-0">
          <p class="font-bold">{{ locatingPick ? '正在查找…' : pickLocation?.title || pickLookupMessage || '等待扫码' }}</p>
          <template v-if="pickLocation">
            <p class="break-all text-xs">{{ pickLocation.code }}</p>
            <p v-if="pickLocation.warehouse" class="break-words text-xs">{{ pickLocation.warehouse }}</p>
            <button v-if="pickLocation.orderId != null" type="button" class="mt-1 text-sm font-semibold underline"
              @click="openPick(pickLocation.orderId, pickLocation.code)">打开拣货单</button>
          </template>
        </div>
        <div v-if="pickLocation?.shelfNo" class="result-slot">
          <p class="text-xs font-semibold">{{ pickLocation.current ? '库位' : '原库位' }}</p>
          <p class="break-all font-mono text-3xl font-bold leading-none">{{ pickLocation.shelfNo }}</p>
        </div>
      </div>
    </section>

    <AdminQueryBar v-if="isPicking" v-model="query.keyword" label="拣货与合包查询" input-label="查询订单或快递单号"
      clearable placeholder="订单号 / 快递单号 / 成品箱号" :max-length="100" :busy="loading" @search="search" @reset="resetQuery">
      <input v-model.trim="query.customerKeyword" type="search" class="admin-query-control picking-customer"
        aria-label="查询客户" placeholder="客户姓名或代码" maxlength="100" />
      <AdminDateRange v-model:from="query.dateFrom" v-model:to="query.dateTo" label="提交" @search="search" />
      <select v-model="query.area" class="admin-query-control picking-zone" aria-label="库位分区"
        :disabled="!station.currentCode" @keydown.enter.prevent="search">
        <option value="">全部分区</option>
        <option v-for="zone in pickingZones" :key="zone" :value="zone ? 'z:' + zone : 'legacy'">{{ zone || '未分区' }}</option>
      </select>
    </AdminQueryBar>

    <AdminQueryBar v-else v-model="query.keyword" :label="queueTitle + '查询'" input-label="订单号或成品箱号"
      clearable placeholder="订单号 / 成品箱号" :max-length="100" :busy="loading" icon="search" @search="search" @reset="resetQuery">
      <div class="queue-customer">
        <el-autocomplete v-model="query.customerKeyword" clearable :fetch-suggestions="suggestOrderCustomers"
          :trigger-on-focus="false" :debounce="160" aria-label="查询客户" placeholder="客户姓名或代码" maxlength="100"
          @select="search" @keydown.enter.prevent="search">
          <template #default="{ item }">
            <strong>{{ item.name }}</strong> <span v-if="item.username !== item.name">{{ item.username }}</span>
            <span class="text-xs text-slate-500"> {{ item.code }}</span>
          </template>
        </el-autocomplete>
      </div>
      <AdminDateRange v-model:from="query.dateFrom" v-model:to="query.dateTo" label="提交" @search="search" />
    </AdminQueryBar>

    <div v-if="isPicking" class="admin-query admin-list-actions justify-between">
      <span class="font-semibold" aria-live="polite">已选 {{ selectedIds.length }} 单</span>
      <div class="flex flex-wrap gap-2">
        <button type="button" class="admin-query-button admin-query-outline" @click="openTopCreate">手工建单</button>
        <button type="button" class="admin-query-button" @click="batchExport">{{ selectedIds.length ? '导出所选' : '导出当前页' }}</button>
        <button type="button" class="admin-query-button admin-query-outline" :disabled="!selectedIds.length" @click="batchRemark">批量备注</button>
        <button type="button" class="admin-query-button admin-query-danger" :disabled="!selectedIds.length" @click="batchDelete">批量删除</button>
      </div>
    </div>

    <div class="admin-table-card">
      <div ref="orderTableScroll" class="admin-table-scroll">
      <table class="admin-record-table" :class="{ 'picking-table': isPicking }">
        <colgroup v-if="isPicking">
          <col style="width: 3rem" /><col /><col style="width: 20%" />
          <col style="width: 19%" /><col style="width: 11rem" /><col style="width: 7.5rem" />
        </colgroup>
        <colgroup v-else>
          <col style="width: 20%" /><col style="width: 15%" /><col style="width: 24%" /><col style="width: 16%" /><col v-if="!isPaymentHistory" />
        </colgroup>
        <thead>
          <tr>
            <th v-if="isPicking" class="w-8"><input type="checkbox" aria-label="选择当前页订单" :checked="allSelected" @change="toggleAll" /></th>
            <th>集运订单</th>
            <th>客户</th>
            <th>{{ isPicking || isPackedQueue || queue === 'PENDING_QUOTE' ? '包裹' : isShipmentHistory ? '国际运单号' : '费用' }}</th>
            <th>{{ isShipmentHistory ? '发货时间' : isPaymentHistory ? '收款时间' : '提交时间' }}</th>
            <th v-if="!isPaymentHistory">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="loading || list.length === 0">
            <td :colspan="isPicking ? 6 : isPaymentHistory ? 4 : 5">
              <p>{{ loading ? '加载中…' : failed ? '订单加载失败' : hasOrderFilters ? '没有匹配的订单' : '当前队列没有订单' }}</p>
              <button v-if="failed && !loading" type="button" class="mt-2 text-primary" @click="loadList">重新加载</button>
            </td>
          </tr>
          <tr v-for="item in list" v-else :key="item.id" data-detail @click.stop="showMore(item)" :class="{ 'is-selected': (isPicking && selectedIds.includes(item.id)) || (detailItem?.id === item.id) }">
            <td v-if="isPicking" @click.stop><input v-model="selectedIds" type="checkbox" :aria-label="'选择订单 ' + item.orderNo" :value="item.id" /></td>
            <td>
              <button class="admin-table-link max-w-full truncate" :title="item.orderNo" @click.stop="showMore(item)">{{ item.orderNo }}</button>
              <p class="text-xs text-outline">{{ statusText(item.status) }}</p>
            </td>
            <td>
              <p class="truncate" :title="item.customerName || item.username">{{ item.customerName || item.username || '—' }}</p>
              <p class="text-xs text-outline">{{ item.customerCode || '' }}</p>
            </td>
            <td v-if="isPicking">已拣 {{ item.pickedCount ?? 0 }} / {{ item.packageCount ?? 0 }} 件<span v-if="item.warehouseCode"> · {{ item.warehouseCode }}</span></td>
            <td v-else-if="isPackedQueue || queue === 'PENDING_QUOTE'">
              <p v-for="boxNo in item.boxNos" :key="boxNo" class="font-mono" :title="'内部成品箱号 ' + boxNo">{{ boxNo }}</p>
              <p class="text-xs text-outline">{{ item.packageCount ?? 0 }} 个小包裹 → {{ item.boxCount ?? 0 }} 个成品包裹</p>
            </td>
            <td v-else-if="isShipmentHistory">
              <p class="font-mono">{{ item.internationalNo || '—' }}</p>
              <p class="text-xs text-outline">{{ item.carrier || item.channelName || '' }}</p>
              <p v-for="box in item.shippingBoxes" :key="box.boxNo" class="text-xs text-outline">
                {{ box.boxNo }}<span v-if="box.trackNo"> · {{ box.trackNo }}</span>
                <a @click.stop v-if="/^https?:\/\//i.test(box.labelUrl ?? '')" :href="box.labelUrl" target="_blank"
                  rel="noopener noreferrer" class="ml-2 text-primary">本箱面单</a>
              </p>
            </td>
            <td v-else>
              <template v-if="queue === 'PENDING_PAY'">
                <p>应付 ¥{{ money(item.payableAmount) }}</p>
                <p v-if="item.paidAmount != null" class="text-xs text-outline">已登记 ¥{{ money(item.paidAmount) }}</p>
              </template>
              <p v-else-if="isPaymentHistory">实收 ¥{{ money(item.paidAmount) }}</p>
              <p v-else>计费重 {{ item.billingWeight ?? '—' }} kg</p>
            </td>
            <td class="text-xs">{{ formatDate(isShipmentHistory ? item.shipTime : isPaymentHistory ? item.payTime : item.createdAt) }}</td>
            <td v-if="!isPaymentHistory" @click.stop>
              <div class="admin-table-actions" @click.stop>
                <button v-if="isPicking" class="admin-table-action font-semibold" @click="openPick(item.id)">{{ item.status === 'PENDING_PACK' ? '继续合包' : item.pickedCount > 0 ? '继续拣货' : '开始拣货' }}</button>
                <button v-if="item.status === 'PENDING_QUOTE' && (isPackedQueue || queue === 'PENDING_QUOTE')"
                  class="admin-table-action font-semibold" @click="openQuote(item)">报价</button>
                <template v-if="isPackedQueue && item.payStatus === 1">
                  <a v-if="isLabelLink(item.labelUrl)" :href="item.labelUrl" target="_blank" rel="noopener noreferrer"
                    class="admin-table-action">打印面单</a>
                  <template v-else>
                    <a v-for="box in (item.shippingBoxes || [])" v-show="isLabelLink(box.labelUrl)" :key="box.boxNo"
                      :href="isLabelLink(box.labelUrl) ? box.labelUrl : undefined" target="_blank" rel="noopener noreferrer"
                      class="admin-table-action">打印 {{ box.boxNo }} 面单</a>
                  </template>
                </template>
                <button v-if="queue === 'PENDING_PAY'" type="button" class="admin-table-action font-semibold" @click="openReceipt(item)">确认到账</button>
                <a v-if="isShipmentHistory && /^https?:\/\//i.test(item.labelUrl ?? '')" :href="item.labelUrl" target="_blank" rel="noopener noreferrer" class="admin-table-action">查看正式面单</a>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
      </div>
      <AdminListPager v-model:size="query.size" :page="query.current" :total="total"
        :label="queueTitle + '分页'" unit="单" :disabled="loading" @change="changeOrderPage" />
    </div>

    <el-dialog v-model="receiptVisible" :title="'确认收款 · ' + (receiptOrder?.orderNo ?? '')"
      width="min(480px, 95vw)" :show-close="!receiptSaving"
      :close-on-click-modal="!receiptSaving" :close-on-press-escape="!receiptSaving">
      <form class="space-y-4" @submit.prevent="submitReceipt">
        <p>应收 ¥{{ money(receiptOrder?.payableAmount) }}。核对线下实际到账金额和凭证后再提交。</p>
        <label class="block text-sm">
          实收金额（元）
          <input v-model="receipt.amount" type="number" min="0.01" step="0.01" required class="input-field mt-1 w-full" />
        </label>
        <label class="block text-sm">
          收款凭证号
          <input v-model.trim="receipt.reference" maxlength="100" required class="input-field mt-1 w-full" />
        </label>
        <p v-if="receiptError" role="alert" class="text-sm text-error">{{ receiptError }}</p>
        <button type="submit" class="btn-primary px-4 py-2" :disabled="receiptSaving">
          {{ receiptSaving ? '正在保存…' : '确认到账并转入待发货' }}
        </button>
      </form>
    </el-dialog>

    <OrderPickDialog v-model:visible="pickVisible" :order-id="currentOrderId" :initial-tracking-no="initialPickCode" @done="loadList" @packed="onPacked" />
    <OrderQuoteDialog v-model:visible="quoteVisible" :order-id="currentOrderId" @done="onQuoted" />
    <BusinessRecord v-model="detailItem" type="order" :rows="list" v-slot="{row}">
      <el-button @click="openRowRemark(row)">添加备注</el-button>
      <el-button v-if="isPicking" type="primary" @click="detailItem=null; openPick(row.id)">{{ row.status === 'PENDING_PACK' ? '继续合包' : row.pickedCount > 0 ? '继续拣货' : '开始拣货' }}</el-button>
      <el-button v-if="row.status === 'PENDING_QUOTE'" type="primary" @click="detailItem=null; openQuote(row)">报价</el-button>
      <el-button v-if="queue === 'PENDING_PAY'" type="primary" @click="detailItem=null; openReceipt(row)">确认到账</el-button>
    </BusinessRecord>
    <el-dialog v-model="manualCreateVisible" title="手工新增待拣货订单" width="min(980px, 96vw)">
      <div class="grid grid-cols-2 gap-3">
        <el-select
          v-model="manualForm.userId"
          filterable
          remote
          reserve-keyword
          clearable
          placeholder="选择用户"
          :remote-method="searchUsers"
          :loading="userLoading"
          @change="handleUserChange"
        >
          <el-option v-for="u in userOptions" :key="u.id" :label="`${u.realName || u.username} (${u.customerCode || '-'})`" :value="u.id" />
        </el-select>
        <el-input :model-value="`${manualForm.userId || '-'} / ${manualForm.customerCode || '-'}`" disabled placeholder="用户ID / 客户代码" />
        <el-input v-model="manualForm.receiverName" placeholder="收货人" />
        <el-input v-model="manualForm.receiverPhone" placeholder="电话" />
        <el-input v-model="manualForm.receiverAddress" placeholder="地址" />
        <el-input v-model="manualForm.receiverPassport" placeholder="护照" />
        <el-input v-model="manualForm.receiverPostCode" placeholder="邮编" />
        <el-input v-model="manualForm.warehouseCode" placeholder="仓库" />
        <el-input v-model="manualForm.remark" class="col-span-2" placeholder="备注" />
      </div>
      <div class="mt-4 flex items-center justify-between">
        <p class="text-sm font-semibold">包裹明细</p>
        <el-button size="small" @click="addManualPackage">新增包裹行</el-button>
      </div>
      <div class="space-y-2 mt-2 max-h-[300px] overflow-auto">
        <div v-for="(p, i) in manualForm.packages" :key="i" class="grid grid-cols-12 gap-2 items-center">
          <el-input v-model="p.trackingNo" class="col-span-3" placeholder="包裹单号" />
          <el-input v-model="p.goodsName" class="col-span-2" placeholder="物品名" />
          <el-input-number v-model="p.itemWeight" class="col-span-2" :min="0" :precision="2" placeholder="物品重量" />
          <el-input v-model="p.shelfNo" class="col-span-2" placeholder="货位" />
          <el-input v-model="p.remark" class="col-span-2" placeholder="备注" />
          <el-button class="col-span-1" type="danger" plain @click="removeManualPackage(i)">删</el-button>
        </div>
      </div>
      <template #footer>
        <el-button @click="manualCreateVisible = false">取消</el-button>
        <el-button type="primary" @click="submitManualCreate">创建待拣货订单</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import BusinessRecord from '@/components/admin/BusinessRecord.vue' 
import { confirmDeletion } from '@/utils/confirmDeletion'
import { computed, nextTick, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminOpsApi, warehouseApi } from '@/api/adminOps'
import { useWarehouseStationStore } from '@/store/warehouseStation'
import { userManageApi } from '@/api/userManage'
import WarehousePageHeader from '@/components/admin/WarehousePageHeader.vue'
import AdminQueryBar from '@/components/admin/AdminQueryBar.vue'
import AdminDateRange from '@/components/admin/AdminDateRange.vue'
import AdminListPager from '@/components/admin/AdminListPager.vue'
import OrderPickDialog from './components/OrderPickDialog.vue'
import TrackingScanInput from './components/TrackingScanInput.vue'
import OrderQuoteDialog from './components/OrderQuoteDialog.vue'

const route = useRoute()
const station = useWarehouseStationStore()
const loading = ref(false)
const failed = ref(false)
const warehouseFilter = ref('')
const queueTitles = {
  PICK_PACK_QUEUE: '拣货与合包',
  PACKED_ORDERS: '已打包包裹',
  PENDING_QUOTE: '待报价',
  PENDING_PAY: '待付款',
  SHIPMENT_HISTORY: '发货记录',
  PAYMENT_HISTORY: '人工收款记录',
}
const handoff = ref<{ orderNo: string; message: string; path: string; action: string }>()
const activeOrderNo = ref('')
const props = defineProps<{ queue: keyof typeof queueTitles }>()
const queueTitle = computed(() => queueTitles[props.queue])
const isPicking = computed(() => props.queue === 'PICK_PACK_QUEUE')
const isPackedQueue = computed(() => props.queue === 'PACKED_ORDERS')
const isShipmentHistory = computed(() => props.queue === 'SHIPMENT_HISTORY')
const isPaymentHistory = computed(() => props.queue === 'PAYMENT_HISTORY')
const receiptVisible = ref(false)
const receiptSaving = ref(false)
const receiptError = ref('')
const receiptOrder = ref<{ id: number; orderNo: string; payableAmount?: number }>()
const receipt = ref({ amount: '', reference: '' })
const list = ref<any[]>([])
const total = ref(0)
const selectedIds = ref<number[]>([])
const currentOrderId = ref<number>()
const pickVisible = ref(false)
const pickScanner = ref<InstanceType<typeof TrackingScanInput>>()
const initialPickCode = ref('')
const locatingPick = ref(false)
const pickLookupMessage = ref('')
const pickLocation = ref<{
  code: string
  orderId?: number
  warehouse?: string
  shelfNo?: string
  current: boolean
  title: string
}>()
let pickLookupVersion = 0
let matchedPick: { code: string; id: number } | undefined
const quoteVisible = ref(false)
const detailItem = ref<any>(null)
const manualCreateVisible = ref(false)
const userOptions = ref<any[]>([])
const userLoading = ref(false)
const manualForm = ref<any>({
  userId: undefined,
  customerCode: '',
  receiverName: '',
  receiverPhone: '',
  receiverAddress: '',
  receiverPassport: '',
  receiverPostCode: '',
  warehouseCode: '',
  remark: '',
  packages: [{ trackingNo: '', goodsName: '', itemWeight: undefined, shelfNo: '', remark: '' }],
})

const emptyQuery = (keyword = '', size = 20) => ({
  keyword,
  customerKeyword: '',
  area: '',
  dateFrom: '',
  dateTo: '',
  current: 1,
  size,
})
const query = ref(emptyQuery())
const appliedQuery = ref(emptyQuery())
const hasOrderFilters = computed(() => {
  const { keyword, customerKeyword, area, dateFrom, dateTo } = appliedQuery.value
  return Boolean(keyword || customerKeyword || area || dateFrom || dateTo)
})
const orderTableScroll = ref<HTMLDivElement>()

const pickingSlots = ref<{ zoneCode?: string; fullSlotCode: string }[]>([])
const pickingZones = computed(() => [...new Set(pickingSlots.value.map(slot => slot.zoneCode || ''))])

let customerSuggestionVersion = 0
type CustomerSuggestion = { value: string; name: string; username: string; code: string }
async function suggestOrderCustomers(text: string, done: (items: CustomerSuggestion[]) => void) {
  const version = ++customerSuggestionVersion
  if (!text.trim()) return done([])
  try {
    const { data } = await userManageApi.searchCustomers(text.trim(), 20)
    if (version !== customerSuggestionVersion || text !== query.value.customerKeyword) return
    done((data || []).map((u: any) => {
      const name = u.realName || u.username || ''
      return { value: name, name, username: u.username || '', code: u.customerCode || '' }
    }))
  } catch {
    if (version === customerSuggestionVersion) done([])
  }
}

let listRequest = 0

async function loadList() {
  const requestId = ++listRequest
  loading.value = true
  failed.value = false
  list.value = []
  selectedIds.value = []
  orderTableScroll.value?.scrollTo({ top: 0 })
  try {
    const warehouseCode = isPicking.value ? station.currentCode || undefined : warehouseFilter.value || undefined
    const { area, ...filters } = appliedQuery.value
    const res = await adminOpsApi.orderList({ ...filters,
      zoneCode: area.startsWith('z:') ? area.slice(2) : undefined,
      noZone: area === 'legacy' || undefined,
      current: query.value.current, size: query.value.size, warehouseCode,
      status: props.queue === 'PENDING_PAY' ? 'PAYMENT_QUEUE' : props.queue })
    if (requestId !== listRequest) return
    list.value = res.data?.records || []
    total.value = res.data?.total || 0
    const lastPage = Math.max(1, Math.ceil(total.value / query.value.size))
    if (!list.value.length && query.value.current > lastPage) {
      query.value.current = lastPage
      await loadList()
    }
  } catch (e: any) {
    if (requestId !== listRequest) return
    list.value = []
    total.value = 0
    failed.value = true
  } finally {
    if (requestId === listRequest) loading.value = false
  }
}

function statusText(status: string) {
  const map: Record<string, string> = {
    PENDING_PICK: '待拣货',
    PENDING_PACK: '已下架，待合包',
    PENDING_QUOTE: '待报价',
    PENDING_PAY: '待支付',
    PENDING_CONFIRM: '待确认到账',
    PENDING_SHIP: '待发货',
    SHIPPED: '已发货',
    COMPLETED: '已完成',
    OUTBOUND: '已出库',
    CANCELLED: '已取消',
    REFUNDING: '退款中',
    REFUNDED: '退款完成',
  }
  return map[status] || status || '未知'
}

function money(v: any) {
  if (v === null || v === undefined || v === '') return '0.00'
  return Number(v).toFixed(2)
}

function openReceipt(order: { id: number; orderNo: string; payableAmount?: number }) {
  receiptOrder.value = order
  receipt.value = { amount: '', reference: '' }
  receiptError.value = ''
  receiptVisible.value = true
}

async function submitReceipt() {
  if (!receiptOrder.value || receiptSaving.value) return
  const amount = String(receipt.value.amount)
  if (!/^\d+(?:\.\d{1,2})?$/.test(amount) || Number(amount) <= 0 || Number(amount) !== Number(receiptOrder.value.payableAmount)) {
    receiptError.value = '实收金额须与订单应付金额一致'
    return
  }
  if (!receipt.value.reference) {
    receiptError.value = '请填写收款凭证号'
    return
  }
  receiptSaving.value = true
  receiptError.value = ''
  try {
    await adminOpsApi.recordPaymentReceipt(receiptOrder.value.id, {
      amount,
      reference: receipt.value.reference,
    })
    handoff.value = { orderNo: receiptOrder.value.orderNo, message: '已确认到账', path: '/admin/shipment', action: '前往发货' }
    receiptVisible.value = false
    ElMessage.success('已记录到账，订单进入待发货')
    await loadList()
  } catch (error) {
    receiptError.value = error instanceof Error ? error.message : '确认收款失败'
  } finally {
    receiptSaving.value = false
  }
}

async function canOpenScannedPick(code: string) {
  const response = await adminOpsApi.findPickOrder(code)
  if (typeof response.data !== 'number') return false
  matchedPick = { code, id: response.data }
  return true
}

async function openScannedPick(code: string) {
  if (locatingPick.value || pickVisible.value) return
  const version = ++pickLookupVersion
  locatingPick.value = true
  pickLookupMessage.value = ''
  pickLocation.value = undefined
  try {
    const cached = matchedPick?.code === code ? matchedPick.id : undefined
    matchedPick = undefined
    const id = cached ?? (await adminOpsApi.findPickOrder(code)).data
    const orderId = typeof id === 'number' ? id : undefined
    const [{ data: parcel }, detail] = await Promise.all([
      adminOpsApi.locateStock(code),
      orderId == null ? undefined : adminOpsApi.orderPickDetail(orderId),
    ])
    if (version !== pickLookupVersion) return
    if (!parcel) {
      pickLookupMessage.value = '未找到该快递单号'
      return
    }
    const item = detail?.data?.items?.find((entry: { trackingNo: string }) =>
      entry.trackingNo.toUpperCase() === code.toUpperCase())
    const current = parcel.status === 20 || parcel.status === 25
    const shelfNo = current ? parcel.shelfNo : item?.shelfNo
    const warehouseCode = parcel.warehouseCode || detail?.data?.warehouseCode
    if (warehouseCode) await station.load()
    if (version !== pickLookupVersion) return
    let title = '未找到可拣货的订单'
    if (orderId != null && current) title = shelfNo ? '已找到包裹' : '包裹未登记库位'
    else if (orderId != null) title = '包裹已下架'
    else if (current && shelfNo) title = '已找到库位，暂无拣货单'
    pickLocation.value = {
      code,
      orderId,
      warehouse: station.warehouses.find(warehouse => warehouse.code === warehouseCode)?.name || warehouseCode,
      shelfNo,
      current,
      title,
    }
  } catch (error) {
    if (version === pickLookupVersion) {
      pickLookupMessage.value = error instanceof Error && error.message.includes('不存在')
        ? '未找到该快递单号' : '查询失败，请重新扫码'
    }
  } finally {
    if (version === pickLookupVersion) {
      locatingPick.value = false
      await nextTick()
      if (!pickVisible.value) pickScanner.value?.focus()
    }
  }
}

watch(pickVisible, async visible => {
  if (!visible) {
    await nextTick()
    pickScanner.value?.focus()
  }
})

function openPick(orderId: number, trackingNo = '') {
  initialPickCode.value = trackingNo
  currentOrderId.value = orderId
  pickVisible.value = true
}
function openQuote(item: any) {
  activeOrderNo.value = item.orderNo
  currentOrderId.value = item.id
  quoteVisible.value = true
}
function isLabelLink(url?: string) {
  return /^https?:\/\//i.test(url || '')
}

async function onPacked(orderNo: string) {
  const orderId = currentOrderId.value
  handoff.value = { orderNo, message: '已打包，进入待报价', path: '/admin/quote-queue', action: '前往待报价' }
  await nextTick()
  if (isPicking.value && orderId !== undefined && currentOrderId.value === orderId) {
    openQuote({ orderNo, id: orderId })
  }
}

function onQuoted() {
  handoff.value = { orderNo: activeOrderNo.value, message: '报价已确认', path: '/admin/payment-queue', action: '查看付款进度' }
  void loadList()
}

function showMore(item: any) {
  detailItem.value = item
}

function toggleAll(event: Event) {
  const checked = (event.target as HTMLInputElement).checked
  selectedIds.value = checked ? list.value.map((item) => item.id) : []
}

const allSelected = computed(() => list.value.length > 0 && selectedIds.value.length === list.value.length)

function batchExport() {
  const rows = (selectedIds.value.length ? list.value.filter((x) => selectedIds.value.includes(x.id)) : list.value)
    .map((x) => [x.orderNo, statusText(x.status), x.customerName, x.receiverName, x.billingWeight ?? 0, x.payableAmount ?? 0])
  const header = ['订单号', '状态', '客户', '收件人', '计费重', '应付']
  const csv = [header.join(','), ...rows.map((r) => r.map((v) => `"${String(v ?? '').replace(/"/g, '""')}"`).join(','))].join('\n')
  const blob = new Blob(['\uFEFF' + csv], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `orders-${Date.now()}.csv`
  a.click()
  URL.revokeObjectURL(url)
}

async function batchRemark() {
  if (!selectedIds.value.length) {
    ElMessage.warning('请先选择订单')
    return
  }
  try {
    const { value } = await ElMessageBox.prompt('请输入批量备注内容', '批量备注', {
      confirmButtonText: '保存',
      cancelButtonText: '取消',
    })
    await adminOpsApi.writeOperationLog({
      operationType: 'ORDER_BATCH_REMARK',
      targetType: 'ORDER',
      targetNo: selectedIds.value.join(','),
      description: value || '',
      extra: { orderIds: selectedIds.value },
    })
    ElMessage.success(`已记录 ${selectedIds.value.length} 条订单备注`)
  } catch {
    // cancelled
  }
}
async function openRowRemark(item: any) {
  try {
    const { value } = await ElMessageBox.prompt('请输入备注内容', '备注', {
      inputValue: item.adminRemark || item.customerRemark || '',
      inputPlaceholder: '例如：已联系客户确认地址信息',
      confirmButtonText: '保存',
      cancelButtonText: '取消',
    })
    await adminOpsApi.writeOperationLog({
      operationType: 'ORDER_REMARK',
      targetType: 'ORDER',
      targetId: item.id,
      targetNo: item.orderNo,
      description: value || '',
      extra: { orderId: item.id, remark: value || '' },
    })
    detailItem.value = null
    ElMessage.success('备注已保存')
    await loadList()
  } catch {
    // cancelled
  }
}
function openTopCreate() {
  manualCreateVisible.value = true
}
async function searchUsers(keyword: string) {
  userLoading.value = true
  try {
    const res = await userManageApi.searchCustomers(keyword, 20)
    userOptions.value = res.data || []
  } finally {
    userLoading.value = false
  }
}
function handleUserChange(v: number) {
  const u = userOptions.value.find((x: any) => x.id === v)
  manualForm.value.customerCode = u?.customerCode || ''
  if (!manualForm.value.receiverName) manualForm.value.receiverName = u?.realName || u?.username || ''
  if (!manualForm.value.receiverPhone) manualForm.value.receiverPhone = u?.phone || ''
}
function addManualPackage() {
  manualForm.value.packages.push({ trackingNo: '', goodsName: '', itemWeight: undefined, shelfNo: '', remark: '' })
}
function removeManualPackage(index: number | string) {
  manualForm.value.packages.splice(Number(index), 1)
  if (!manualForm.value.packages.length) addManualPackage()
}
async function submitManualCreate() {
  if (!manualForm.value.userId) {
    ElMessage.warning('请先选择用户')
    return
  }
  const packages = (manualForm.value.packages || []).filter((x: any) => x.trackingNo)
  if (!packages.length) {
    ElMessage.warning('请至少填写一个包裹')
    return
  }
  const res = await adminOpsApi.orderManualCreate({
    userId: manualForm.value.userId,
    receiverName: manualForm.value.receiverName,
    receiverPhone: manualForm.value.receiverPhone,
    receiverAddress: manualForm.value.receiverAddress,
    receiverPassport: manualForm.value.receiverPassport,
    receiverPostCode: manualForm.value.receiverPostCode,
    warehouseCode: manualForm.value.warehouseCode,
    remark: manualForm.value.remark,
    packages,
  })
  manualCreateVisible.value = false
  ElMessage.success('手工待拣货订单已创建')
  await search()
  if (res.data) openPick(Number(res.data))
}
async function batchDelete() {
  if (!selectedIds.value.length) {
    ElMessage.warning('请先勾选订单')
    return
  }
  try {
    const ids = [...selectedIds.value]
    await confirmDeletion(`选中的 ${ids.length} 个订单`)
    await adminOpsApi.orderBatchDelete({ ids })
    ElMessage.success('批量删除完成')
    selectedIds.value = []
    await loadList()
  } catch (e: any) {
    const msg = e?.response?.data?.message
    if (msg) ElMessage.error(msg)
  }
}
function formatDate(date?: string) {
  return date ? new Date(date).toLocaleString('zh-CN') : '-'
}

function changeOrderPage(page: number) {
  query.value.current = page
  return loadList()
}

function search() {
  const { dateFrom, dateTo } = query.value
  if (dateFrom && dateTo && dateFrom > dateTo) {
    ElMessage.warning('结束日期不能早于开始日期')
    return
  }
  appliedQuery.value = { ...query.value }
  return changeOrderPage(1)
}

function resetQuery() {
  query.value = emptyQuery('', query.value.size)
  return search()
}

watch(() => [props.queue, route.query.orderNo], () => {
  pickLookupVersion++
  locatingPick.value = false
  pickLookupMessage.value = ''
  pickLocation.value = undefined
  matchedPick = undefined
  handoff.value = undefined
  receiptVisible.value = false
  pickVisible.value = false
  quoteVisible.value = false
  manualCreateVisible.value = false
  detailItem.value = null
  query.value = emptyQuery(typeof route.query.orderNo === 'string' ? route.query.orderNo : '')
  void station.load()
  void search()
}, { immediate: true })

watch([isPicking, () => station.currentCode], async ([picking, warehouse], _, onCleanup) => {
  let active = true
  onCleanup(() => { active = false })
  pickingSlots.value = []
  if (!picking) return
  query.value.area = appliedQuery.value.area = ''
  if (!warehouse) return
  try {
    const { data } = await warehouseApi.slots(warehouse)
    if (active) pickingSlots.value = data || []
  } catch {
    // Orders can still be searched by their other filters.
  }
}, { immediate: true })

watch(() => station.currentCode, () => {
  if (isPicking.value) void changeOrderPage(1)
})
</script>


<style scoped>
.queue-heading { display: flex; flex-wrap: wrap; align-items: center; gap: .5rem 1.25rem; padding: 1rem 0 .125rem; }
.queue-heading select { appearance: auto; max-width: 14rem; min-height: 1.875rem; padding-block: .125rem; }
.queue-customer { width: 11rem; }
.queue-customer :deep(.el-autocomplete) { width: 100%; }
.queue-customer :deep(.el-input__wrapper) { border-radius: .45rem; box-shadow: inset 0 0 0 1px #bdc9d9; }
.queue-customer :deep(.el-input__wrapper.is-focus) { box-shadow: inset 0 0 0 1px #005bbf; }
.queue-customer :deep(.el-input__inner) { border: 0; box-shadow: none; padding: 0; font-size: .8125rem; }
.admin-table-actions { display: flex; flex-wrap: wrap; align-items: center; gap: .25rem .75rem; }
.picking-customer { width: 9.5rem; }
.picking-zone { width: 6.5rem; appearance: auto; }
.picking-scan .scan-feedback {
  min-height: 5rem;
  flex-basis: clamp(17rem, 27%, 24rem);
  margin-left: auto;
}
.picking-scan .scan-controls { flex-basis: 19rem; }
@media (max-width: 640px) {
  .picking-scan .scan-feedback { flex-basis: 100%; margin-left: 0; }
}
.picking-table td:first-child, .picking-table th:first-child { text-align: center; }
</style>
