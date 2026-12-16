<template>
  <div class="mx-auto max-w-5xl space-y-4 p-4 md:p-6">
    <header><h2 class="text-2xl font-bold">我的集运订单</h2></header>
    <div class="flex flex-wrap gap-2">
      <button v-for="tab in tabs" :key="tab.value" type="button" :aria-pressed="stage === tab.value"
        :class="['rounded-xl px-3 py-2 text-sm font-medium', stage === tab.value ? 'bg-primary text-white' : 'bg-surface-container']"
        @click="changeStage(tab.value)">{{ tab.label }}</button>
    </div>

    <p v-if="loading" class="card text-center text-sm" role="status">加载订单中…</p>
    <p v-else-if="failed" class="card text-center text-sm">订单加载失败，请重试。 <button class="text-primary" @click="loadOrders">重试</button></p>
    <div v-else-if="!orders.length" class="card space-y-3 text-center">
      <p>{{ stage ? '当前阶段没有订单' : '这里还没有集运订单' }}</p>
      <button v-if="stage" type="button" class="text-primary" @click="changeStage('')">查看全部订单</button>
      <RouterLink v-else to="/user/parcels?status=20" class="inline-block text-primary">查看已入库包裹</RouterLink>
    </div>
    <article v-for="order in orders" :key="order.id" class="card space-y-3">
      <div class="flex flex-wrap items-center justify-between gap-2">
        <h3 class="break-all font-mono font-bold">{{ order.orderNo }}</h3>
        <span class="badge badge-pending">{{ order.statusDesc || '处理中' }}</span>
      </div>
      <p class="text-sm text-on-surface-variant">{{ nextStep(order.status) }}</p>
      <dl class="grid grid-cols-2 gap-3 text-sm sm:grid-cols-4">
        <div><dt class="text-outline">入库包裹</dt><dd>{{ order.parcelIds?.length ?? 0 }} 件</dd></div>
        <div v-if="order.boxCount"><dt class="text-outline">成品箱</dt><dd>{{ order.boxCount }} 箱</dd></div>
        <div v-if="order.channelName"><dt class="text-outline">运输渠道</dt><dd>{{ order.channelName }}</dd></div>
        <div v-if="order.payableAmount != null && order.status >= 40 && order.status !== 100">
          <dt class="text-outline">{{ displayedPaid(order) ? '实收金额' : '应付金额' }}</dt>
          <dd class="font-bold text-primary">¥{{ money(displayedPaid(order) ? (order.paidAmount ?? 0) : order.payableAmount) }}</dd>
        </div>
      </dl>
      <div v-if="order.receiverAddressLabel" class="rounded-lg bg-surface-container-low p-3 text-sm">
        <p class="font-medium">收件人 {{ order.receiverName }} {{ order.receiverPhone }}</p>
        <p class="break-words">{{ order.receiverAddressLabel }}</p>
      </div>
      <div class="flex flex-wrap gap-2 border-t border-outline-variant/20 pt-3">
        <button type="button" class="btn-secondary px-3 py-2 text-sm" @click="openDetails(order)">查看详情</button>
        <RouterLink v-if="isShipped(order.status)" :to="{ path: '/user/tracking', query: { orderId: order.id } }"
          class="btn-primary px-3 py-2 text-sm">查看物流</RouterLink>
        <button v-if="order.status === 40 && wechatEnabled" type="button" class="btn-primary px-3 py-2 text-sm"
          @click="openPayment(order)">微信付款</button>
        <span v-if="order.warehouseCancellationRequired && order.status === 60" class="self-center text-sm text-on-surface-variant">
          如需取消请联系人工客服。
        </span>
        <button v-if="[10, 20, 30, 40].includes(order.status) && !order.warehouseCancellationRequired" type="button" class="btn-secondary px-3 py-2 text-sm" 
          @click="cancellingOrderId = order.id; cancellationOpen = true">取消订单</button>
      </div>
    </article>
    <el-pagination v-if="total > pageSize" v-model:current-page="current" :page-size="pageSize" :total="total"
      layout="prev, pager, next" @current-change="loadOrders" />

    <el-dialog v-model="detailsOpen" :title="'集运订单 · ' + (details?.orderNo || '')" width="min(640px, 94vw)">
      <p v-if="detailsLoading" role="status">正在读取订单详情…</p>
      <p v-else-if="detailsFailed" role="alert">暂时无法加载订单详情。</p>
      <div v-else-if="details" class="space-y-3">
        <p>状态 {{ details.statusDesc }}</p>
        <p v-if="details.receiverAddressLabel" class="break-words">收件地址 {{ details.receiverAddressLabel }}</p>
        <section v-if="details.parcelTrackingNos?.length">
          <h4 class="font-semibold">本单合运的国内快递</h4>
          <p v-for="no in details.parcelTrackingNos" :key="no" class="break-all font-mono">{{ no }}</p>
        </section>
        <button v-if="details.status === 40 && wechatEnabled" type="button" class="btn-primary px-3 py-2"
          @click="detailsOpen = false; openPayment(details)">微信付款</button>
        <section v-if="details.shippingBoxes?.length" class="space-y-1">
          <h4 class="font-semibold">成品箱运单号</h4>
          <p v-for="box in details.shippingBoxes" :key="box.boxNo" class="break-all">{{ box.boxNo }} · {{ box.trackNo }}</p>
        </section>
        <p v-else-if="details.internationalNo" class="break-all">国际运单号 {{ details.internationalNo }} {{ details.carrier || '' }}</p>
      </div>
    </el-dialog>
    <el-dialog v-model="paymentOpen" title="微信扫码付款" width="min(420px, 94vw)"
      :show-close="!paymentBusy" :close-on-click-modal="!paymentBusy" :close-on-press-escape="!paymentBusy">
      <div v-if="paymentOrder" class="space-y-3">
        <p class="font-bold">{{ paymentOrder.orderNo }} · ¥{{ money(paymentOrder.payableAmount ?? 0) }}</p>
        <p v-if="paymentQr">使用手机微信扫一扫付款。已付款可点击「核实到账」。</p>
        <img v-if="paymentQr" :src="paymentQr" alt="微信支付二维码" class="mx-auto w-56 h-56" />
        <p v-if="paymentExpiry" class="text-sm text-outline">有效期至 {{ paymentExpiry.replace('T', ' ') }}</p>
        <p v-if="paymentMessage" role="status" class="text-sm">{{ paymentMessage }}</p>
        <div class="flex flex-wrap gap-2">
          <button v-if="!paymentQr" type="button" class="btn-primary px-3 py-2" :disabled="paymentBusy" @click="getPaymentCode">获取付款码</button>
          <button type="button" class="btn-secondary px-3 py-2" :disabled="paymentBusy" @click="refreshPayment">核实到账</button>
          <button type="button" class="btn-secondary px-3 py-2" :disabled="paymentBusy" @click="closePayment">关闭微信付款</button>
        </div>
      </div>
    </el-dialog>
    <CancelParcelDialog v-model="cancellationOpen" :order-id="cancellingOrderId" @done="onCancelled" />
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import QRCode from 'qrcode'
import { useRoute, useRouter } from 'vue-router'
import CancelParcelDialog from '@/components/returns/CancelParcelDialog.vue'
import { ElMessage } from 'element-plus'
import { orderApi } from '@/api/order'

interface Order {
  id: number
  orderNo: string
  status: number
  statusDesc?: string
  parcelIds?: number[]
  parcelTrackingNos?: string[]
  boxCount?: number
  payableAmount?: number
  warehouseCancellationRequired?: boolean
  paidAmount?: number
  channelName?: string
  receiverAddressLabel?: string
  receiverName?: string
  receiverPhone?: string
  internationalNo?: string
  shippingBoxes?: { boxNo: string; trackNo: string }[]
  carrier?: string
}

const route = useRoute()
const router = useRouter()
const tabs = [
  { label: '全部', value: '' },
  { label: '仓库处理中', value: 'warehouse' },
  { label: '付款处理', value: 'payment' },
  { label: '待发货', value: 'shipping' },
  { label: '运输中', value: 'transit' },
  { label: '历史订单', value: 'closed' },
]
const legacyStages: Record<string, string> = {
  '10': 'warehouse', '20': 'warehouse', '30': 'warehouse', '40': 'payment', '50': 'payment',
  '60': 'shipping', '70': 'transit', '80': 'closed', '90': 'closed', '100': 'closed', '110': 'closed', '120': 'closed',
}
const stage = ref('')
const pageSize = 10
const current = ref(1)
const total = ref(0)
const orders = ref<Order[]>([])
const loading = ref(false)
const failed = ref(false)
const cancellationOpen = ref(false)
const cancellingOrderId = ref<number>()
const detailsOpen = ref(false)
const detailsLoading = ref(false)
const detailsFailed = ref(false)
const details = ref<Order>()
const wechatEnabled = ref(false)
const paymentOpen = ref(false)
const paymentBusy = ref(false)
const paymentOrder = ref<Order>()
const paymentQr = ref('')
const paymentExpiry = ref('')
const paymentMessage = ref('')

onMounted(async () => {
  try {
    wechatEnabled.value = Boolean((await orderApi.wechatPayEnabled()).data)
  } catch {
    // Keep checkout unavailable until server capabilities can be verified.
  }
})



async function openPayment(order: Order) {
  paymentOrder.value = order
  paymentOpen.value = true
  paymentQr.value = ''
  paymentExpiry.value = ''
  paymentMessage.value = ''
  await getPaymentCode()
}

async function getPaymentCode() {
  const order = paymentOrder.value
  if (!order || paymentBusy.value) return
  paymentBusy.value = true
  paymentMessage.value = ''
  try {
    let { data } = await orderApi.pay(order.id)
    if (!data.paid && !data.codeUrl) ({ data } = await orderApi.pay(order.id))
    if (data.paid) return await finishPayment()
    if (data.codeUrl) {
      paymentQr.value = await QRCode.toDataURL(data.codeUrl, { width: 240, margin: 2 })
      paymentExpiry.value = data.expiresAt
    }
  } finally {
    paymentBusy.value = false
  }
}

async function refreshPayment() {
  const order = paymentOrder.value
  if (!order || paymentBusy.value) return
  paymentBusy.value = true
  try {
    if ((await orderApi.refreshPayment(order.id)).data) await finishPayment()
    else paymentMessage.value = '暂未确认到账，请稍后再查'
  } finally {
    paymentBusy.value = false
  }
}

async function closePayment() {
  const order = paymentOrder.value
  if (!order || paymentBusy.value) return
  paymentBusy.value = true
  try {
    if ((await orderApi.closePayment(order.id)).data) await finishPayment()
    else {
      paymentQr.value = ''
      paymentExpiry.value = ''
      paymentMessage.value = '微信付款已关闭'
    }
  } finally {
    paymentBusy.value = false
  }
}

async function finishPayment() {
  paymentOpen.value = false
  ElMessage.success('已确认到账，订单进入待发货')
  await loadOrders()
}

let listRequest = 0
let detailRequest = 0

watch(() => route.query.orderId, orderId => {
  const id = typeof orderId === 'string' && /^[1-9]\d*$/.test(orderId) ? Number(orderId) : NaN
  if (Number.isSafeInteger(id)) void openDetails({ id, orderNo: '', status: 0 })
}, { immediate: true })

watch(() => [route.query.stage, route.query.status], ([queryStage, legacyStatus]) => {
  const requestedStage = typeof queryStage === 'string' ? queryStage : legacyStages[String(legacyStatus)] ?? ''
  stage.value = tabs.some(tab => tab.value === requestedStage) ? requestedStage : ''
  current.value = 1
  loadOrders()
}, { immediate: true })

function changeStage(value: string) {
  if (stage.value !== value) router.replace({ path: route.path, query: value ? { stage: value } : {} })
}

async function loadOrders() {
  const request = ++listRequest
  loading.value = true
  failed.value = false
  orders.value = []
  try {
    const response = await orderApi.list({ stage: stage.value || undefined, current: current.value, size: pageSize })
    if (request !== listRequest) return
    orders.value = response.data?.records ?? []
    total.value = response.data?.total ?? 0
  } catch {
    if (request === listRequest) {
      failed.value = true
      total.value = 0
    }
  } finally {
    if (request === listRequest) loading.value = false
  }
}

async function openDetails(order: Order) {
  const request = ++detailRequest
  details.value = order
  detailsOpen.value = true
  detailsLoading.value = true
  detailsFailed.value = false
  try {
    const response = await orderApi.detail(order.id)
    if (request === detailRequest) details.value = response.data
  } catch {
    if (request === detailRequest) detailsFailed.value = true
  } finally {
    if (request === detailRequest) detailsLoading.value = false
  }
}

async function onCancelled() {
  ElMessage.success('已取消集运申请，请在包裹页查看后续处理进度')
  current.value = 1
  await loadOrders()
}

function isShipped(status: number) {
  return status === 70 || status === 80
}

function nextStep(status: number) {
  return ({
    10: '仓库将按本单拣取已选包裹。',
    20: '仓库正在合包，并会记录封箱实重。',
    30: '包裹已打包，等待仓库核价。',
    40: wechatEnabled.value ? '报价已出，可以微信付款。' : '报价已出，请联系仓库确认付款方式。',
    50: '等待仓库核实实际到账。',
    60: '仓库已确认收款，等待发货。',
    70: '已发货，可查询国际运单号和运输进度。',
    80: '本单已完成，可查看历史物流。',
  } as Record<number, string>)[status] ?? ''
}

function displayedPaid(order: Order) {
  return order.status >= 60 && order.paidAmount != null
}

function money(value: number) {
  return Number(value).toFixed(2)
}
</script>
