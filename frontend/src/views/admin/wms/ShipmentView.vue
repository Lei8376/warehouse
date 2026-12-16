<template>
  <div class="w-full p-4 md:p-6">
    <header class="page-header mb-4 flex flex-wrap items-start justify-between gap-3">
      <div>
        <h2 class="page-title">发货与扫码出库</h2>
        <p class="page-subtitle">确认到账且运单、面单就绪后，实际交运时扫码出库。</p>
      </div>
      <RouterLink to="/admin/shipment-history" class="btn-secondary px-4 py-2">发货记录</RouterLink>
    </header>

    <section aria-labelledby="shipment-scan-title" class="mb-4 space-y-2 rounded-2xl bg-surface-container-lowest p-4 shadow-card">
      <h3 id="shipment-scan-title" class="font-bold">扫码确认实际出库</h3>
      <p class="text-sm text-on-surface-variant">扫描成品箱号或箱内任一原入库单号。每次确认一箱，全部箱子出库后订单进入已发货。</p>
      <TrackingScanInput ref="scanner" label="确认出库" placeholder="扫码或输入成品箱号 / 原入库单号" :busy="scanning" @scan="scanShipment" />
      <p v-if="scanResult" role="status" class="text-sm font-medium text-primary">{{ scanResult }}</p>
      <p v-if="scanError" role="alert" class="text-sm text-error">{{ scanError }}</p>
    </section>
    <form class="admin-query mb-3" @submit.prevent="search">
      <label class="admin-query-icon-field admin-query-main admin-query-wide">
        <span class="material-symbols-outlined" aria-hidden="true">search</span>
        <input aria-label="查询待发货订单" v-model="keyword" class="admin-query-control" placeholder="订单号、成品箱号、收件人或电话" />
      </label>
      <button type="submit" class="admin-query-button admin-query-primary">查询</button>
      <button type="button" class="admin-query-button" @click="clearSearch">重置</button>
    </form>

    <div class="overflow-x-auto rounded-2xl bg-surface-container-lowest shadow-card">
      <table class="data-table w-full">
        <thead>
          <tr><th>集运订单</th><th>收件人</th><th>成品箱号</th><th>发货进度</th><th>下一步</th></tr>
        </thead>
        <tbody>
          <tr v-if="loading || !orders.length">
            <td colspan="5" class="py-10 text-center">
              <p>{{ loading ? '加载中…' : failed ? '加载失败' : activeKeyword ? '没有匹配的待发货订单' : '暂无已付款的待发货订单' }}</p>
              <button v-if="failed && !loading" type="button" class="mt-2 text-primary" @click="loadOrders()">重新加载</button>
            </td>
          </tr>
          <tr v-for="order in orders" data-detail @click="inspectRow($event, order)" :class="{ 'is-selected': inspected?.id === order.id }" v-else :key="order.id">
            <td class="font-mono font-bold text-primary">{{ order.orderNo }}</td>
            <td>{{ order.receiverName || '—' }}</td>
            <td>
              <div v-for="box in boxesOf(order)" :key="box.boxNo" class="py-1">
                <p class="font-mono">{{ box.boxNo }}</p>
                <p v-if="box.trackNo" class="text-xs text-outline">{{ box.trackNo }}</p>
                <a v-if="isLabelLink(box.labelUrl)" :href="box.labelUrl" target="_blank"
                  rel="noopener noreferrer" class="text-xs text-primary">打印本箱面单</a>
                <span v-if="box.dispatched" class="text-xs text-outline"> · 已出库</span>
              </div>
            </td>
            <td>
              <span :class="['badge', readyToScan(order) ? 'badge-success' : 'badge-pending']">
                {{ shippingStatus(order) }}
              </span>
              <p v-if="order.channelName" class="mt-1 text-xs text-outline">{{ order.channelName }}</p>
              <p v-if="order.huomcWaybillNo" class="text-xs text-outline">货满舱单号 {{ order.huomcWaybillNo }}</p>
              <p v-if="order.providerWaybillNo" class="text-xs text-outline">服务商单号 {{ order.providerWaybillNo }}</p>
              <p v-if="order.channelWaybillNo" class="text-xs text-outline">渠道单号 {{ order.channelWaybillNo }}</p>
            </td>
            <td>
              <div class="flex flex-wrap items-center gap-2">
                <a v-if="isLabelLink(order.labelUrl)" :href="order.labelUrl" target="_blank" rel="noopener noreferrer" class="text-primary">打印面单</a>
                <button v-if="!order.bookingPending && !order.shippingPrepared && !readyToScan(order)" class="btn-primary px-3 py-1"
                  @click="openShipment(order)">取运单号</button>
                <button v-if="order.providerType === 'HUOMC'" type="button" class="btn-secondary px-3 py-1"
                  :disabled="order.bookingPending || refreshingOrder != null || submitting" @click="refreshShipment(order)">
                  {{ refreshingOrder === order.id ? '补查中…' : '补查运单 / 面单' }}
                </button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <el-pagination v-if="total > pageSize" v-model:current-page="current" class="mt-4"
      :page-size="pageSize" :total="total" layout="prev, pager, next" @current-change="loadOrders()" />

    <el-dialog v-model="dialogOpen" :title="'取运单号 · ' + (selected?.orderNo ?? '')" width="min(480px, 95vw)"
      :show-close="!submitting" :close-on-click-modal="!submitting" :close-on-press-escape="!submitting">
      <form class="space-y-4" @submit.prevent="submitShipment">
        <p class="text-sm text-on-surface-variant">运输方式：{{ selected?.channelName || '未配置' }}</p>
        <p v-if="selected?.boxNos?.length" class="text-sm text-on-surface-variant">内部成品箱号：{{ selected.boxNos.join('、') }}</p>
        <fieldset v-if="selected?.providerType !== 'HUOMC' && selected?.providerType !== 'MANUAL'">
          <legend class="mb-2 text-sm font-bold">取号方式</legend>
          <div class="flex flex-wrap gap-4 text-sm">
            <label><input v-model="mode" value="automatic" type="radio" :disabled="submitting" /> 渠道取号</label>
            <label><input v-model="mode" value="manual" type="radio" :disabled="submitting" /> 录入已有运单号</label>
          </div>
          <p v-if="mode === 'automatic'" class="mt-2 text-sm text-outline">适用于已配置自动对接的渠道。</p>
        </fieldset>
        <div v-if="mode === 'manual' && (selected?.boxNos?.length ?? 0) > 1" class="space-y-2">
          <label v-for="boxNo in selected?.boxNos" :key="boxNo" class="block text-sm">
            {{ boxNo }} 运单号
            <input v-model.trim="manualTracking[boxNo]" maxlength="64" required class="input-field mt-1 w-full" />
          </label>
        </div>
        <label v-else-if="mode === 'manual'" class="block text-sm">
          国际运单号
          <input v-model.trim="form.internationalNo" class="input-field mt-1 w-full"
            maxlength="64" required placeholder="承运商已提供的国际运单号" />
        </label>
        <label class="block text-sm">
          承运商
          <input v-model.trim="form.carrier" class="input-field mt-1 w-full" />
        </label>
        <label class="block text-sm">
          预计到达日期
          <input v-model="form.estimatedArrival" type="date" class="input-field mt-1 w-full" />
        </label>
        <p v-if="shipmentError" role="alert" class="text-sm text-error">{{ shipmentError }}</p>
        <button type="submit" class="btn-primary px-4 py-2" :disabled="submitting">
          {{ submitting ? '正在处理…' : mode === 'automatic' ? '向渠道取号' : '保存运单号' }}
        </button>
      </form>
    </el-dialog>
  </div>
  <BusinessRecord v-model="inspected" type="order" :rows="orders" />
</template>

<script setup lang="ts">
const inspected = ref<any>(null)
function inspectRow(event: MouseEvent, row: any) {
  if (!(event.target as Element).closest('input,button,a,label,select,textarea')) inspected.value = row
}
import BusinessRecord from '@/components/admin/BusinessRecord.vue' 
import { nextTick, onUnmounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import TrackingScanInput from '../ops/components/TrackingScanInput.vue'
import { ElMessage } from 'element-plus'
import { adminOpsApi } from '@/api/adminOps'
import { parcelApi } from '@/api/parcel'

interface ShipmentOrder {
  id: number
  orderNo: string
  receiverName?: string
  channelName?: string
  boxNos?: string[]
  internationalNo?: string
  labelUrl?: string
  bookingPending?: boolean
  providerType?: string
  shippingPrepared?: boolean
  providerWaybillNo?: string
  channelWaybillNo?: string
  huomcWaybillNo?: string
  shippingBoxes?: { boxNo: string; trackNo?: string; labelUrl?: string; dispatched?: boolean }[]
}

const route = useRoute()
const pageSize = 20
const current = ref(1)
const total = ref(0)
const keyword = ref('')
const activeKeyword = ref('')
const orders = ref<ShipmentOrder[]>([])
const loading = ref(false)
const failed = ref(false)
const dialogOpen = ref(false)
const submitting = ref(false)
const shipmentError = ref('')
const mode = ref<'automatic' | 'manual'>('automatic')
const refreshingOrder = ref<number>()
const manualTracking = ref<Record<string, string>>({})
const selected = ref<ShipmentOrder>()
const form = ref({ internationalNo: '', carrier: '', estimatedArrival: '' })
let listRequest = 0
const scanner = ref<InstanceType<typeof TrackingScanInput>>()
const scanning = ref(false)
const scanResult = ref('')
const scanError = ref('')

function boxesOf(order: ShipmentOrder): NonNullable<ShipmentOrder['shippingBoxes']> {
  return order.shippingBoxes ?? (order.boxNos || []).map(boxNo => ({ boxNo, trackNo: order.internationalNo }))
}

function isLabelLink(value?: string) {
  return /^https?:\/\//i.test(value ?? '')
}

function readyToScan(order: ShipmentOrder) {
  const boxes = boxesOf(order)
  return boxes.length > 0 && boxes.every(box => box.trackNo
    && (order.providerType !== 'HUOMC' || isLabelLink(order.labelUrl) || isLabelLink(box.labelUrl)))
}

function shippingStatus(order: ShipmentOrder) {
  if (order.bookingPending) return '正在生成面单'
  const boxes = boxesOf(order)
  const dispatched = boxes.filter(box => box.dispatched).length
  if (dispatched) return `已出库 ${dispatched}/${boxes.length} 箱`
  if (readyToScan(order)) return '待扫码出库'
  if (order.shippingPrepared) return boxes.every(box => box.trackNo) ? '待补面单' : '待补运单号'
  return order.providerType === 'HUOMC' ? '面单未就绪，请先补查' : '待取国际运单号'
}

async function refreshShipment(order: ShipmentOrder) {
  if (refreshingOrder.value != null) return
  refreshingOrder.value = order.id
  try {
    await parcelApi.assignShipment({ orderId: order.id, refreshOnly: true })
    await loadOrders()
    ElMessage.success('已更新货满舱运单资料')
  } catch {
    // The API client shows the current provider status.
  } finally {
    refreshingOrder.value = undefined
  }
}

async function scanShipment(trackingNo: string) {
  if (scanning.value) return
  scanning.value = true
  scanResult.value = ''
  scanError.value = ''
  try {
    const { data } = await parcelApi.scanShipment(trackingNo)
    const label = data.boxNo || data.orderNo
    scanResult.value = data.alreadyShipped
      ? `${label} 已出库 · ${data.internationalNo}`
      : `${label} 出库成功 · ${data.internationalNo}${data.orderShipped ? ' · 订单全部出库' : ''}`
    await loadOrders()
  } catch (error) {
    scanError.value = error instanceof Error ? error.message : '扫码未完成，请核对后重试'
  } finally {
    scanning.value = false
    await nextTick()
    scanner.value?.focus()
  }
}

let pendingTimer: ReturnType<typeof setTimeout> | undefined
onUnmounted(() => {
  ++listRequest
  clearTimeout(pendingTimer)
})

async function loadOrders(background = false) {
  clearTimeout(pendingTimer)
  const requestId = ++listRequest
  loading.value = !background
  failed.value = false
  if (!background) orders.value = []
  try {
    const res = await adminOpsApi.orderList({
      status: 'READY_TO_SHIP', current: current.value, size: pageSize, keyword: activeKeyword.value,
    })
    if (requestId !== listRequest) return
    orders.value = res.data?.records ?? []
    if (orders.value.some(order => order.bookingPending)) {
      pendingTimer = setTimeout(() => loadOrders(true), 2500)
    }
    total.value = res.data?.total ?? 0
    const lastPage = Math.max(1, Math.ceil(total.value / pageSize))
    if (!orders.value.length && current.value > lastPage) {
      current.value = lastPage
      await loadOrders()
    }
  } catch {
    if (requestId === listRequest) failed.value = true
  } finally {
    if (requestId === listRequest) loading.value = false
  }
}

function search() {
  activeKeyword.value = keyword.value.trim()
  current.value = 1
  return loadOrders()
}

function clearSearch() {
  keyword.value = ''
  void search()
}

function openShipment(order: ShipmentOrder) {
  mode.value = order.providerType === 'MANUAL' ? 'manual' : 'automatic'
  manualTracking.value = {}
  selected.value = order
  form.value = { internationalNo: '', carrier: '', estimatedArrival: '' }
  shipmentError.value = ''
  dialogOpen.value = true
}

async function submitShipment() {
  if (!selected.value || submitting.value) return
  submitting.value = true
  shipmentError.value = ''
  try {
    await parcelApi.assignShipment({
      orderId: selected.value.id,
      internationalNo: mode.value === 'manual' && (selected.value.boxNos?.length ?? 0) <= 1 ? form.value.internationalNo : undefined,
      boxTrackingNos: mode.value === 'manual' && (selected.value.boxNos?.length ?? 0) > 1 ? manualTracking.value : undefined,
      carrier: form.value.carrier || undefined,
      estimatedArrival: form.value.estimatedArrival || undefined,
    })
    dialogOpen.value = false
    ElMessage.success('发货资料已保存，请按列表状态操作')
    await loadOrders()
    await nextTick()
    scanner.value?.focus()
  } catch (error) {
    shipmentError.value = error instanceof Error ? error.message : '未取得运单号，请核对渠道设置后重试'
  } finally {
    submitting.value = false
  }
}

watch(() => route.query.orderNo, (orderNo) => {
  keyword.value = typeof orderNo === 'string' ? orderNo : ''
  void search()
}, { immediate: true })
</script>
