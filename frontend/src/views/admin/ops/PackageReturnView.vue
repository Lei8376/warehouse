<template>
  <div class="warehouse-page warehouse-list">
    <WarehousePageHeader title="退货与回库" :busy="legacy && loading" @refresh="refresh" />
    <AdminQueryBar v-model="keyword" label="退货与回库查询" input-label="查询单号"
      :placeholder="legacy ? '快递单号 / 扫码' : '快递单号 / 扫码 / 退货或集运单号'"
      :max-length="100" wide clearable @search="search" @reset="reset">
      <input v-model="customer" class="admin-query-control return-customer" type="search" maxlength="100"
        aria-label="查询客户" placeholder="客户姓名或代码" @keydown.enter.prevent="search" />
      <AdminDateRange v-model:from="dateFrom" v-model:to="dateTo" :label="dateLabel" @search="search" />
    </AdminQueryBar>
    <div class="admin-query admin-list-actions">
      <div class="admin-query-segments" role="group" aria-label="退货与回库分类">
        <button class="admin-query-button" :aria-pressed="tab === 'PENDING'" @click="select('PENDING')">全部待处理</button>
        <button class="admin-query-button" :aria-pressed="tab === 'RESTOCK'" @click="select('RESTOCK')">待回库</button>
        <div ref="menu" class="return-menu" @mouseenter="expanded = true" @mouseleave="expanded = false"
          @keydown.esc="expanded = false" @focusout="leaveMenu">
          <button class="admin-query-button" :aria-pressed="tab === 'RETURNS'" :aria-expanded="expanded"
            aria-controls="return-stages" @click="select('RETURNS'); expanded = true" @keydown.down.prevent="expanded = true">
            待退货{{ tab === 'RETURNS' && stage !== 'RETURNS' ? ' · ' + stages[stage] : '' }} ▾
          </button>
          <div v-show="expanded" id="return-stages" role="group" aria-label="退货进度">
            <button v-for="(label, key) in stages" :key="key" :aria-pressed="tab === 'RETURNS' && stage === key"
              @click="select('RETURNS', key)">{{ label }}</button>
          </div>
        </div>
        <button class="admin-query-button" :aria-pressed="tab === 'HISTORY'" @click="select('HISTORY')">处理历史</button>
        <button class="admin-query-button" :aria-pressed="tab === 'RETURNED'" @click="select('RETURNED')">退货历史</button>
      </div>
      <div v-if="tab === 'HISTORY'" class="admin-query-segments" role="group" aria-label="历史分类">
        <button class="admin-query-button" :aria-pressed="!legacy" @click="legacy = false">回库与留仓</button>
        <button class="admin-query-button" :aria-pressed="legacy" @click="legacy = true">下架记录</button>
      </div>
    </div>
    <ParcelCancellationTable v-if="!legacy" :key="queue + station.currentCode" :queue="queue" :warehouse="station.currentCode"
      :keyword="trackingNo" :filters="filters" :search-version="searchVersion" :refresh-version="refreshVersion" v-model:size="pageSize" />
    <div v-else class="admin-table-card">
      <div class="admin-table-scroll" ref="tableScroll">
        <table class="admin-record-table">
          <colgroup><col style="width: 28%" /><col style="width: 25%" /><col style="width: 11rem" /><col /></colgroup>
          <thead><tr><th>快递单号</th><th>客户姓名</th><th>下架时间</th><th>去向或原因</th></tr></thead>
          <tbody>
            <tr v-if="loading"><td colspan="4">正在加载退货与回库…</td></tr>
            <tr v-else-if="loadError"><td colspan="4">加载失败，请重试。</td></tr>
            <tr v-else-if="!records.length"><td colspan="4">暂无符合条件的退货与回库</td></tr>
            <tr v-for="item in records" v-else :key="item.id" data-detail @click="showHistoryDetail(item)">
              <td><AdminTableText class="font-mono font-bold" :text="item.trackingNo" clickable @activate="showHistoryDetail(item)" /></td>
              <td><AdminTableText :text="item.customerName" /></td>
              <td><AdminTableText :text="item.removedAt?.replace('T', ' ')" /></td>
              <td><AdminTableText :text="item.reason" /></td>
            </tr>
          </tbody>
        </table>
      </div>
      <AdminListPager v-model:size="pageSize" :page="page" :total="total" label="历史下架分页"
        :disabled="loading" @change="loadList" />
    </div>
    <AdminRecordDrawer v-model="historyDetailOpen" title="下架记录详情" :fields="historyFields" />
  </div>
</template>

<script setup lang="ts">
import AdminListPager from '@/components/admin/AdminListPager.vue'
import WarehousePageHeader from '@/components/admin/WarehousePageHeader.vue'

import AdminTableText from '@/components/admin/AdminTableText.vue'
import AdminRecordDrawer from '@/components/admin/AdminRecordDrawer.vue'
import { useWarehouseStationStore } from '@/store/warehouseStation'
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import type { ReturnListFilters } from '@/api/parcelCancellation'
import AdminDateRange from '@/components/admin/AdminDateRange.vue'
import AdminQueryBar from '@/components/admin/AdminQueryBar.vue'
import ParcelCancellationTable from './components/ParcelCancellationTable.vue'
import { adminOpsApi } from '@/api/adminOps'

interface RemovalRecord {
  id: number
  trackingNo: string
  customerName?: string
  removedAt?: string
  reason: string
}

const historyDetailOpen = ref(false)
const historyDetail = ref<RemovalRecord>()
const historyFields = computed<[string, string | undefined][]>(() => {
  const row = historyDetail.value
  if (!row) return []
  return [
    ['快递单号', row.trackingNo], ['客户姓名', row.customerName], ['下架时间', row.removedAt?.replace('T', ' ')], ['去向或原因', row.reason],
  ]
})
function showHistoryDetail(row: RemovalRecord) {
  historyDetail.value = row
  historyDetailOpen.value = true
}

const station = useWarehouseStationStore()
const stages = { RETURNS: '全部', QUOTE: '待报价', PAYMENT: '待付款', DISPATCH: '待寄出' }
type Tab = 'PENDING' | 'RESTOCK' | 'RETURNS' | 'HISTORY' | 'RETURNED'
const tab = ref<Tab>('PENDING')
const stage = ref<keyof typeof stages>('RETURNS')
const queue = computed(() => tab.value === 'RETURNS' ? stage.value : tab.value)
const legacy = ref(false)
const dateLabel = computed(() => {
  if (legacy.value) return '下架'
  if (tab.value === 'RETURNED') return '寄出'
  if (tab.value === 'HISTORY') return '完成'
  return '申请'
})
const expanded = ref(false)
const menu = ref<HTMLElement>()

function select(next: Tab, filter: keyof typeof stages = 'RETURNS') {
  tab.value = next
  stage.value = filter
  legacy.value = false
  expanded.value = false
}

function leaveMenu(event: FocusEvent) {
  if (!menu.value?.contains(event.relatedTarget as Node | null)) expanded.value = false
}
function outside(event: Event) {
  if (!menu.value?.contains(event.target as Node)) expanded.value = false
}
onMounted(() => document.addEventListener('pointerdown', outside))
onUnmounted(() => document.removeEventListener('pointerdown', outside))

function reset() {
  customer.value = ''
  dateFrom.value = ''
  dateTo.value = ''
  search()
}
const keyword = ref('')
const trackingNo = ref('')
const customer = ref('')
const dateFrom = ref('')
const dateTo = ref('')
const filters = ref<ReturnListFilters>({})
const searchVersion = ref(0)
const records = ref<RemovalRecord[]>([])
const page = ref(1)
const pageSize = ref(20)
const tableScroll = ref<HTMLDivElement>()
const refreshVersion = ref(0)
function refresh() {
  if (legacy.value) void loadList(page.value)
  else refreshVersion.value++
}
const total = ref(0)
const loading = ref(false)
const loadError = ref(false)
let requestVersion = 0

function search() {
  if (dateFrom.value && dateTo.value && dateFrom.value > dateTo.value) {
    ElMessage.warning('开始日期不能晚于结束日期')
    return
  }
  trackingNo.value = keyword.value.trim()
  filters.value = {
    customer: customer.value.trim() || undefined,
    dateFrom: dateFrom.value || undefined,
    dateTo: dateTo.value || undefined,
  }
  searchVersion.value++
  if (legacy.value) void loadList(1)
}

watch([legacy, () => station.currentCode], () => {
  if (legacy.value) void loadList(1)
})

async function loadList(current = 1) {
  tableScroll.value?.scrollTo({ top: 0 })
  const version = ++requestVersion
  loading.value = true
  loadError.value = false
  try {
    const { data } = await adminOpsApi.stockRemovals({ current, size: pageSize.value, warehouse: station.currentCode, trackingNo: trackingNo.value || undefined, ...filters.value })
    if (version !== requestVersion) return
    records.value = data.records
    total.value = data.total
    page.value = current
  } catch {
    if (version !== requestVersion) return
    loadError.value = true
    records.value = []
    total.value = 0
  } finally {
    if (version === requestVersion) loading.value = false
  }
}

</script>

<style scoped>
.return-customer { width: 9.5rem; }
.return-menu,
.return-menu + .admin-query-button { margin-inline-start: -1px; }
.return-menu { position: relative; display: flex; }
.return-menu:has(> button[aria-pressed="true"]) { z-index: 1; }
.return-menu:has(> button[aria-expanded="true"], > button:focus-visible) { z-index: 3; }
.return-menu > button { border-radius: 0; }
.return-menu > button[aria-pressed=true] { background: #005bbf; color: white; border-color: #005bbf; }
#return-stages { position: absolute; z-index: 10; top: 100%; left: 0; min-width: 8rem; width: 100%; padding: .25rem; background: white; border: 1px solid #d8e1eb; border-radius: .5rem; box-shadow: 0 5px 15px #152c481a; }
#return-stages button { display: block; width: 100%; text-align: left; padding: .45rem .7rem; border-radius: .3rem; }
#return-stages button:hover, #return-stages button[aria-pressed=true] { background: #edf4fd; color: #005bbf; }
</style>
