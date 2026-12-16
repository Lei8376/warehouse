<template>
  <div class="w-full p-4 md:p-6 animate-[fadeIn_0.3s_ease]">
    <header class="page-header flex items-start justify-between gap-4">
      <div>
        <h2 class="page-title">包裹列表</h2>
        <p class="page-subtitle">管理客户预报包裹与入库前后的集运台账，支持批量认领、备注和仓库筛选。</p>
      </div>
      <div class="flex flex-wrap gap-2">
        <button @click="showReportHint" class="btn-secondary flex items-center gap-2">
          <span class="material-symbols-outlined text-base">post_add</span>批量报备
        </button>
        <button @click="showClaimHint" class="btn-secondary flex items-center gap-2">
          <span class="material-symbols-outlined text-base">person_search</span>批量认领
        </button>
        <button @click="goInbound()" class="btn-primary flex items-center gap-2">
          <span class="material-symbols-outlined text-base">qr_code_scanner</span>去包裹入库
        </button>
      </div>
    </header>

    <div class="bg-surface-container-lowest rounded-3xl p-5 mb-5 shadow-card space-y-3">
      <div class="grid grid-cols-1 md:grid-cols-4 gap-3">
        <input v-model="query.keyword" type="text" placeholder="客户单号、系统单号、客户名称..." class="input-field h-10 text-sm md:col-span-2" />
        <input v-model="query.customerKeyword" type="text" placeholder="客户名称 / 客户代码" class="input-field h-10 text-sm" />
        <input v-model="query.warehouseCode" type="text" placeholder="仓库代码" class="input-field h-10 text-sm" />
      </div>
      <div class="grid grid-cols-1 md:grid-cols-4 gap-3">
        <select v-model="query.status" class="input-field h-10 text-sm">
          <option value="">全部状态</option>
          <option value="10">预报待入库</option>
          <option value="20">已入库</option>
          <option value="30">已出库</option>
          <option value="40">打包中</option>
          <option value="50">已发货</option>
        </select>
        <input v-model="query.dateFrom" type="date" class="input-field h-10 text-sm" />
        <input v-model="query.dateTo" type="date" class="input-field h-10 text-sm" />
        <div class="flex gap-2">
          <button @click="searchPackages" class="btn-primary flex-1 h-10">搜索</button>
          <button @click="resetQuery" class="btn-secondary h-10 px-4">重置</button>
        </div>
      </div>
    </div>

    <div class="flex items-center justify-between mb-3">
      <div class="flex gap-2 flex-wrap">
        <button
          v-for="tab in tabs"
          :key="tab.value || 'all'"
          @click="switchTab(tab.value)"
          :class="[
            'px-4 py-2 rounded-xl text-sm font-bold transition-all',
            query.status === tab.value ? 'bg-primary text-white shadow-primary-sm' : 'bg-surface-container text-on-surface-variant',
          ]"
        >
          {{ tab.label }}
        </button>
      </div>
      <span class="text-xs text-outline">已选 {{ selectedIds.length }} 件</span>
    </div>

    <div class="bg-surface-container-lowest rounded-3xl shadow-card overflow-x-auto">
      <table class="data-table w-full min-w-[1000px]">
        <thead>
          <tr>
            <th class="w-8"><input type="checkbox" class="rounded" @change="toggleAll" :checked="allSelected" /></th>
            <th>客户单号</th>
            <th>客户/系统</th>
            <th>时间</th>
            <th>库位</th>
            <th>重量</th>
            <th>状态</th>
            <th>仓库/货品</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="loading">
            <td colspan="10" class="text-center py-16 text-outline">
              <span class="material-symbols-outlined animate-spin text-3xl block mx-auto mb-2">progress_activity</span>
            </td>
          </tr>
          <tr v-else-if="list.length === 0">
            <td colspan="10" class="text-center py-16">
              <span class="material-symbols-outlined text-5xl block mx-auto mb-3 text-primary/20">inventory_2</span>
              <p class="text-outline text-sm">暂无包裹记录</p>
            </td>
          </tr>
          <tr v-for="item in list" data-detail @click="inspectRow($event, item)" :class="{ 'is-selected': inspected?.id === item.id }" :key="item.id">
            <td><input v-model="selectedIds" type="checkbox" :value="item.id" class="rounded" /></td>
            <td>
              <p class="font-mono text-sm font-bold text-primary">{{ item.trackingNo }}</p>
              <p class="text-[10px] text-outline">{{ item.goodsType || '普通货物' }}</p>
            </td>
            <td>
              <p class="text-sm font-bold text-on-surface">{{ item.customerName || '-' }}</p>
              <p class="font-mono text-[10px] text-outline">{{ item.systemNo || '-' }}</p>
            </td>
            <td class="text-xs text-outline">
              <p>报备: {{ formatDate(item.reportedAt) || '-' }}</p>
              <p>入仓: {{ formatDate(item.inTime) || '未入库' }}</p>
              <p>出库: {{ formatDate(item.outTime) || '-' }}</p>
            </td>
            <td class="text-sm font-bold text-primary">{{ item.shelfNo || '待分配' }}</td>
            <td class="text-sm text-on-surface">{{ item.receivedWeight || '—' }}</td>
            <td><span :class="['badge', packageStatusBadge(item.status)]">{{ packageStatusLabel(item.status) }}</span></td>
            <td class="text-xs text-on-surface-variant">
              <p>{{ item.warehouseCode || 'WH-A1' }} / {{ item.customerCode || '-' }}</p>
              <p>{{ item.chineseName || item.goodsName || '—' }}</p>
            </td>
            <td>
              <div class="flex items-center gap-1">
                <button @click="goInbound(item.trackingNo)" class="text-xs font-bold text-primary hover:bg-primary/8 px-2 py-1.5 rounded-lg">入库</button>
                <button @click="goTransfer(item)" class="text-xs font-bold text-outline hover:bg-surface-container px-2 py-1.5 rounded-lg">转移</button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>

      <div class="flex items-center justify-between px-5 py-4 border-t border-surface-container-low">
        <p class="text-xs text-outline">共 {{ total }} 条</p>
        <div class="flex items-center gap-1">
          <button @click="changePage(query.current - 1)" :disabled="query.current <= 1" class="w-8 h-8 rounded-lg flex items-center justify-center text-outline hover:bg-surface-container disabled:opacity-30">
            <span class="material-symbols-outlined text-sm">chevron_left</span>
          </button>
          <span class="text-sm font-bold px-2">{{ query.current }}</span>
          <button @click="changePage(query.current + 1)" :disabled="query.current * query.size >= total" class="w-8 h-8 rounded-lg flex items-center justify-center text-outline hover:bg-surface-container disabled:opacity-30">
            <span class="material-symbols-outlined text-sm">chevron_right</span>
          </button>
        </div>
      </div>
    </div>
  </div>
  <BusinessRecord v-model="inspected" type="parcel" :rows="list" />
</template>

<script setup lang="ts">
const inspected = ref<any>(null)
function inspectRow(event: MouseEvent, row: any) {
  if (!(event.target as Element).closest('input,button,a,label,select,textarea')) inspected.value = row
}
import BusinessRecord from '@/components/admin/BusinessRecord.vue' 
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import { adminOpsApi } from '@/api/adminOps'
import { parcelApi } from '@/api/parcel'

const router = useRouter()
const loading = ref(false)
const list = ref<any[]>([])
const total = ref(0)
const selectedIds = ref<number[]>([])
let listRequest = 0

const query = ref({
  keyword: '',
  customerKeyword: '',
  warehouseCode: '',
  status: '',
  dateFrom: '',
  dateTo: '',
  current: 1,
  size: 20,
})

const tabs = [
  { label: '全部', value: '' },
  { label: '已签收', value: '5' },
  { label: '待入库', value: '10' },
  { label: '已入库', value: '20' },
  { label: '拼团中', value: '25' },
  { label: '已下架', value: '28' },
  { label: '已打包', value: '40' },
  { label: '已出库', value: '45' },
  { label: '已发货', value: '50' },
  { label: '已退货', value: '60' },
  { label: '已取消', value: '70' },
  { label: '无名包裹', value: 'UNCLAIMED' },
]

const allSelected = computed(() => list.value.length > 0 && selectedIds.value.length === list.value.length)

async function loadList() {
  const requestId = ++listRequest
  loading.value = true
  selectedIds.value = []
  try {
    const res = await adminOpsApi.packageList(query.value)
    if (requestId !== listRequest) return
    list.value = normalizePackageList(res.data?.records || res.data?.list || res.data || [])
    total.value = res.data?.total || list.value.length
  } catch {
    if (requestId !== listRequest) return
    if (query.value.warehouseCode) {
      list.value = []
      total.value = 0
      return
    }
    try {
      const fallback = await parcelApi.parcelList({
        current: query.value.current,
        size: query.value.size,
        status: query.value.status || undefined,
        keyword: query.value.keyword || query.value.customerKeyword || undefined,
      })
      if (requestId !== listRequest) return
      const source = fallback.data?.records || fallback.data?.list || []
      list.value = normalizePackageList(source)
      total.value = fallback.data?.total || source.length
    } catch (e: any) {
      list.value = []
      total.value = 0
      ElMessage.error(e?.response?.data?.message || '加载包裹列表失败')
    }
  } finally {
    if (requestId === listRequest) loading.value = false
  }
}

function normalizePackageList(source: any[]) {
  return source.map((item, index) => ({
    id: item.id ?? index + 1,
    trackingNo: item.trackingNo || item.orderNo || `PKG${String(index + 1).padStart(5, '0')}`,
    systemNo: item.systemNo || item.providerWaybillNo || `SYS-${String(item.id ?? index + 1).padStart(6, '0')}`,
    customerName: item.username || item.realName || `客户${item.userId ?? index + 1}`,
    customerRemark: item.remark || item.customerRemark || '',
    reportedAt: item.createdAt || item.reportedAt,
    inTime: item.inTime,
    shelfNo: item.shelfNo,
    outTime: item.shipTime || item.outTime || item.updatedAt,
    receivedWeight: item.actualWeight ? `${item.actualWeight}kg` : item.receivedWeight || item.weight || '',
    status: String(item.status ?? '10'),
    channelWaybillNo: item.channelWaybillNo || item.internationalNo,
    goodsType: item.goodsType || item.carrier || '',
    warehouseCode: item.warehouseCode || 'WH-A1',
    customerCode: item.customerCode || `CUST-${String(item.userId ?? index + 1).padStart(4, '0')}`,
    chineseName: item.goodsName || item.chineseName,
    customerLevel: item.customerLevel || '标准客户',
    goodsName: item.goodsName,
  }))
}

function packageStatusLabel(status: string) {
  const map: Record<string, string> = {
    '5': '已签收',
    '10': '待入库',
    '20': '已入库',
    '25': '拼团中',
    '28': '已下架',
    '40': '已打包',
    '45': '已出库',
    '50': '已发货',
    '60': '已退货',
    '70': '已取消',
    UNCLAIMED: '无人认领',
  }
  return map[status] || status
}

function packageStatusBadge(status: string) {
  const map: Record<string, string> = {
    '5': 'badge-active',
    '10': 'badge-pending',
    '20': 'badge-active',
    '25': 'badge-grey',
    '28': 'badge-grey',
    '40': 'badge-success',
    '45': 'badge-success',
    '50': 'badge-success',
    '60': 'badge-error',
    '70': 'badge-grey',
    UNCLAIMED: 'badge-error',
  }
  return map[status] || 'badge-grey'
}

function formatDate(date?: string) {
  return date ? new Date(date).toLocaleString('zh-CN') : ''
}

function resetQuery() {
  query.value = { keyword: '', customerKeyword: '', warehouseCode: '', status: '', dateFrom: '', dateTo: '', current: 1, size: 20 }
  loadList()
}

function switchTab(status: string) {
  query.value.status = status
  query.value.current = 1
  loadList()
}

function changePage(page: number) {
  query.value.current = page
  loadList()
}

function toggleAll(event: Event) {
  const checked = (event.target as HTMLInputElement).checked
  selectedIds.value = checked ? list.value.map(item => item.id) : []
}

function goInbound(trackingNo?: string) {
  router.push({
    path: '/admin/package-inbound',
    query: trackingNo ? { trackingNo } : undefined,
  })
}

function goTransfer(item: any) {
  router.push({ path: '/admin/package-transfer', query: { parcelId: String(item.id) } })
}

function showReportHint() {
  ElMessage.info('一期先保留批量报备入口，后续可对接 Excel 导入或批量创建接口')
}

function showClaimHint() {
  ElMessage.info('一期先保留批量认领入口，后续可结合包裹转移接口批量处理')
}

function searchPackages() {
  query.value.current = 1
  void loadList()
}

onMounted(loadList)
</script>
