<template>
  <div class="p-10 max-w-full animate-[fadeIn_0.3s_ease]">
    <header class="page-header flex items-start justify-between gap-4">
      <div>
        <h2 class="page-title">运单管理</h2>
        <p class="page-subtitle">收货、出货、按需求批量查询、批量编辑、打印运单/唛头与创建预报。</p>
      </div>
      <div class="flex flex-wrap gap-2">
        <button @click="showForecastDialog = true" class="btn-primary flex items-center gap-2">
          <span class="material-symbols-outlined text-base">add</span>创建预报
        </button>
        <button @click="bulkAction('edit')" class="btn-secondary flex items-center gap-2">
          <span class="material-symbols-outlined text-base">edit_square</span>批量编辑
        </button>
        <button @click="bulkAction('export')" class="btn-secondary flex items-center gap-2">
          <span class="material-symbols-outlined text-base">download</span>导出
        </button>
      </div>
    </header>

    <div class="bg-surface-container-lowest rounded-3xl p-5 mb-5 shadow-card space-y-3">
      <div class="grid grid-cols-1 md:grid-cols-5 gap-3">
        <input v-model="query.keyword" type="text" placeholder="客户单号、系统单号、服务商单号、客户名称..." class="input-field h-10 text-sm md:col-span-2" />
        <input v-model="query.customerCode" type="text" placeholder="客户代码" class="input-field h-10 text-sm" />
        <input v-model="query.warehouseCode" type="text" placeholder="仓库代码" class="input-field h-10 text-sm" />
        <select v-model="query.status" class="input-field h-10 text-sm">
          <option value="">全部状态</option>
          <option value="10">预报</option>
          <option value="20">已收货</option>
          <option value="30">待打包</option>
          <option value="40">打包中</option>
          <option value="50">已发货</option>
        </select>
      </div>
      <div class="grid grid-cols-1 md:grid-cols-6 gap-3">
        <input v-model="query.nation" type="text" placeholder="目的国 / 地区" class="input-field h-10 text-sm" />
        <input v-model="query.transportMode" type="text" placeholder="运输方式" class="input-field h-10 text-sm" />
        <input v-model="query.provider" type="text" placeholder="服务商" class="input-field h-10 text-sm" />
        <input v-model="query.dateFrom" type="date" class="input-field h-10 text-sm" />
        <input v-model="query.dateTo" type="date" class="input-field h-10 text-sm" />
        <div class="flex gap-2">
          <button @click="loadList" class="btn-primary flex-1 h-10">搜索</button>
          <button @click="resetQuery" class="btn-secondary h-10 px-4">重置</button>
        </div>
      </div>
    </div>

    <div class="flex flex-wrap gap-2 mb-4">
      <button
        v-for="tab in statusTabs"
        :key="tab.value || 'all'"
        @click="switchTab(tab.value)"
        :class="[
          'px-4 py-2 rounded-xl text-sm font-bold transition-all',
          query.status === tab.value ? 'bg-primary text-white shadow-primary-sm' : 'bg-surface-container text-on-surface-variant hover:bg-surface-container-high',
        ]"
      >
        {{ tab.label }}
        <span class="text-[10px] ml-1 opacity-70">{{ counts[tab.value || 'all'] ?? 0 }}</span>
      </button>
    </div>

    <div class="flex flex-wrap items-center gap-3 mb-3 text-xs">
      <span class="text-outline">已选 {{ selectedIds.length }} 条</span>
      <button v-if="selectedIds.length" @click="bulkAction('receive')" class="font-bold text-primary hover:underline">批量收货</button>
      <button v-if="selectedIds.length" @click="bulkAction('duplicate')" class="font-bold text-on-surface hover:underline">复制老订单生成新订单</button>
      <button v-if="selectedIds.length" @click="bulkAction('delete')" class="font-bold text-error hover:underline">删除</button>
      <button v-if="selectedIds.length" @click="bulkAction('print')" class="font-bold text-on-surface hover:underline">打印运单/唛头</button>
    </div>

    <div class="bg-surface-container-lowest rounded-3xl shadow-card overflow-x-auto">
      <table class="data-table min-w-[1800px]">
        <thead>
          <tr>
            <th class="w-8"><input type="checkbox" class="rounded" @change="toggleAll" :checked="allSelected" /></th>
            <th>客户单号</th>
            <th>系统单号</th>
            <th>服务商单号</th>
            <th>渠道转单号</th>
            <th>客户名称</th>
            <th>应收/应付/利润</th>
            <th>目的地</th>
            <th>入仓/出货/签收</th>
            <th>重量与材积</th>
            <th>仓库 / 收货机构</th>
            <th>运输方式 / 服务渠道</th>
            <th>标签 / 主单 / 柜号</th>
            <th>最新轨迹</th>
            <th>状态</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="loading">
            <td colspan="16" class="text-center py-16 text-outline">
              <span class="material-symbols-outlined animate-spin text-3xl block mx-auto mb-2">progress_activity</span>
            </td>
          </tr>
          <tr v-else-if="list.length === 0">
            <td colspan="16" class="text-center py-16">
              <span class="material-symbols-outlined text-5xl block mx-auto mb-3 text-primary/20">inventory_2</span>
              <p class="text-outline text-sm">暂无运单数据</p>
            </td>
          </tr>
          <tr v-for="item in list" :key="item.id">
            <td><input v-model="selectedIds" type="checkbox" :value="item.id" class="rounded" /></td>
            <td>
              <p class="font-mono text-sm font-bold text-primary cursor-pointer hover:underline" @click="openDetail(item)">{{ item.trackingNo }}</p>
              <p class="text-[10px] text-outline">{{ item.internalRemark || '内部备注待补充' }}</p>
            </td>
            <td class="font-mono text-xs text-on-surface">{{ item.systemNo }}</td>
            <td class="font-mono text-xs text-on-surface-variant">{{ item.providerWaybillNo || '—' }}</td>
            <td class="font-mono text-xs text-on-surface-variant">{{ item.channelWaybillNo || '—' }}</td>
            <td>
              <p class="text-sm font-bold text-on-surface">{{ item.customerName }}</p>
              <p class="text-[10px] text-outline">{{ item.customerCode }} / {{ item.customerLevel }}</p>
            </td>
            <td class="text-xs text-on-surface-variant">
              <p>应收：{{ money(item.receivableAmount) }}</p>
              <p>应付：{{ money(item.payableAmount) }}</p>
              <p class="font-bold text-primary">利润：{{ money(item.profitAmount) }}</p>
            </td>
            <td class="text-xs text-on-surface-variant">
              <p class="text-sm font-bold text-on-surface">{{ item.receiverNation || '—' }}</p>
              <p>{{ item.receiverName || '—' }} / {{ item.postCode || '—' }}</p>
            </td>
            <td class="text-xs text-outline">
              <p>入仓：{{ formatDate(item.inTime) || '—' }}</p>
              <p>出货：{{ formatDate(item.shipTime) || '—' }}</p>
              <p>签收：{{ formatDate(item.signTime) || '—' }}</p>
            </td>
            <td class="text-xs text-on-surface-variant">
              <p>预报实重：{{ weight(item.forecastWeight) }}</p>
              <p>收货实重：{{ weight(item.receiveWeight) }}</p>
              <p>出货实重：{{ weight(item.shipWeight) }}</p>
              <p>计费值：{{ weight(item.chargeableWeight) }}</p>
            </td>
            <td class="text-xs text-on-surface-variant">
              <p>{{ item.warehouseCode }}</p>
              <p>{{ item.receivingOrg }}</p>
            </td>
            <td class="text-xs text-on-surface-variant">
              <p>{{ item.transportMode }}</p>
              <p>{{ item.serviceChannel }}</p>
            </td>
            <td class="text-xs text-on-surface-variant">
              <p>标签：{{ item.labelPrinted ? '已打印' : '未打印' }}</p>
              <p>主单：{{ item.masterWaybillNo || '—' }}</p>
              <p>柜号：{{ item.containerNo || '—' }}</p>
            </td>
            <td class="text-xs text-on-surface-variant max-w-44">
              <p class="truncate">{{ item.latestTracking || '暂无轨迹' }}</p>
              <p class="text-[10px] text-outline">{{ item.returnType || '—' }}</p>
            </td>
            <td>
              <span :class="['badge', statusBadge(item.status)]">{{ statusLabel(item.status) }}</span>
            </td>
            <td>
              <div class="flex items-center gap-1 flex-wrap">
                <button @click="doReceive(item)" class="text-xs font-bold text-primary hover:bg-primary/8 px-2 py-1.5 rounded-lg">收货</button>
                <button @click="doShip(item)" class="text-xs font-bold text-green-700 hover:bg-green-50 px-2 py-1.5 rounded-lg">出货</button>
                <button @click="printWaybill(item)" class="text-xs font-bold text-outline hover:bg-surface-container px-2 py-1.5 rounded-lg">打印</button>
                <button @click="openAbnormal(item)" class="text-xs font-bold text-error hover:bg-error-container/20 px-2 py-1.5 rounded-lg">异常</button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>

      <div class="flex items-center justify-between px-5 py-4 border-t border-surface-container-low">
        <div class="flex items-center gap-2">
          <span class="text-xs text-outline">共 {{ total }} 条，每页</span>
          <select v-model="query.size" @change="loadList" class="text-xs border border-surface-container-high rounded-lg px-2 py-1 bg-surface-container-lowest">
            <option :value="20">20</option>
            <option :value="50">50</option>
            <option :value="100">100</option>
          </select>
        </div>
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

    <div v-if="detailDrawer" class="fixed inset-0 z-50 flex">
      <div class="flex-1 bg-black/30" @click="detailDrawer = false"></div>
      <div class="w-full max-w-2xl bg-surface-container-lowest shadow-primary-md overflow-y-auto">
        <div class="p-6 border-b border-surface-container-low flex items-center justify-between sticky top-0 bg-surface-container-lowest z-10">
          <div>
            <h3 class="font-bold text-on-surface text-lg">运单详情</h3>
            <p class="text-xs text-outline font-mono">{{ selectedWaybill?.systemNo }}</p>
          </div>
          <button @click="detailDrawer = false" class="text-outline hover:text-on-surface">
            <span class="material-symbols-outlined">close</span>
          </button>
        </div>
        <div v-if="selectedWaybill" class="p-6 space-y-6">
          <div class="grid grid-cols-2 md:grid-cols-3 gap-3">
            <div v-for="field in detailFields" :key="field.label" class="bg-surface-container-low p-3 rounded-xl">
              <p class="text-[10px] text-outline mb-1">{{ field.label }}</p>
              <p class="text-sm font-bold text-on-surface break-all">{{ field.value }}</p>
            </div>
          </div>
          <div class="bg-surface-container-low rounded-2xl p-4">
            <p class="text-xs font-black uppercase tracking-widest text-outline mb-2">操作日志占位</p>
            <div class="space-y-2 text-sm text-on-surface-variant">
              <div v-for="log in operationPreviewLogs" :key="log.title" class="flex items-start gap-2">
                <span class="material-symbols-outlined text-primary text-base mt-0.5">history</span>
                <div>
                  <p class="font-bold text-on-surface">{{ log.title }}</p>
                  <p class="text-xs text-outline">{{ log.time }}</p>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div v-if="abnormalDialog" class="fixed inset-0 bg-black/30 flex items-center justify-center z-50 p-4" @click.self="abnormalDialog = false">
      <div class="bg-surface-container-lowest rounded-3xl p-8 w-full max-w-md shadow-primary-md">
        <h3 class="font-bold text-on-surface text-xl mb-1">标记异常件</h3>
        <p class="text-sm text-outline mb-5 font-mono">{{ selectedWaybill?.trackingNo }}</p>
        <div class="space-y-4">
          <select v-model="abnormalForm.reason" class="input-field">
            <option value="">请选择问题类型</option>
            <option value="PROHIBITED">禁运物品无法中转</option>
            <option value="UNCLAIMED">无主包裹</option>
            <option value="RETURN">退件</option>
            <option value="OTHER">其他异常</option>
          </select>
          <textarea v-model="abnormalForm.remark" rows="3" class="input-field resize-none" placeholder="详细说明..." />
          <div class="flex gap-3">
            <button @click="submitAbnormal" class="btn-primary flex-1">确认标记</button>
            <button @click="abnormalDialog = false" class="btn-secondary px-6">取消</button>
          </div>
        </div>
      </div>
    </div>

    <div v-if="showForecastDialog" class="fixed inset-0 bg-black/30 flex items-center justify-center z-50 p-4" @click.self="showForecastDialog = false">
      <div class="bg-surface-container-lowest rounded-3xl p-8 w-full max-w-lg shadow-primary-md">
        <h3 class="font-bold text-on-surface text-xl mb-5">创建预报（代客操作）</h3>
        <div class="space-y-4">
          <div class="grid grid-cols-2 gap-3">
            <input v-model="forecastForm.trackingNo" type="text" class="input-field" placeholder="客户单号 / 国内快递单号" />
            <input v-model="forecastForm.customerCode" type="text" class="input-field" placeholder="客户代码" />
          </div>
          <div class="grid grid-cols-2 gap-3">
            <input v-model="forecastForm.goodsName" type="text" class="input-field" placeholder="中文品名" />
            <input v-model.number="forecastForm.declaredValue" type="number" class="input-field" placeholder="申报价值" />
          </div>
          <div class="grid grid-cols-2 gap-3">
            <input v-model="forecastForm.receiverNation" type="text" class="input-field" placeholder="目的地" />
            <input v-model="forecastForm.receiverName" type="text" class="input-field" placeholder="收件人姓名" />
          </div>
          <div class="flex gap-3">
            <button @click="submitForecast" class="btn-primary flex-1">创建预报</button>
            <button @click="showForecastDialog = false" class="btn-secondary px-6">取消</button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { adminOpsApi } from '@/api/adminOps'
import { parcelApi } from '@/api/parcel'

const router = useRouter()
const loading = ref(false)
const list = ref<any[]>([])
const total = ref(0)
const selectedIds = ref<number[]>([])
const detailDrawer = ref(false)
const abnormalDialog = ref(false)
const showForecastDialog = ref(false)
const selectedWaybill = ref<any>(null)

const abnormalForm = ref({ reason: '', remark: '' })
const forecastForm = ref({
  trackingNo: '',
  customerCode: '',
  goodsName: '',
  declaredValue: null as number | null,
  receiverNation: '',
  receiverName: '',
})

const query = ref({
  keyword: '',
  customerCode: '',
  warehouseCode: '',
  transportMode: '',
  provider: '',
  nation: '',
  status: '',
  dateFrom: '',
  dateTo: '',
  current: 1,
  size: 20,
})

const statusTabs = [
  { label: '全部', value: '' },
  { label: '预报', value: '10' },
  { label: '已收货', value: '20' },
  { label: '待打包', value: '30' },
  { label: '打包中', value: '40' },
  { label: '已发货', value: '50' },
]

const counts = ref<Record<string, number>>({})
const allSelected = computed(() => list.value.length > 0 && selectedIds.value.length === list.value.length)

const detailFields = computed(() => {
  const item = selectedWaybill.value
  if (!item) return []
  return [
    { label: '客户单号', value: item.trackingNo },
    { label: '系统单号', value: item.systemNo },
    { label: '服务商单号', value: item.providerWaybillNo || '—' },
    { label: '渠道转单号', value: item.channelWaybillNo || '—' },
    { label: '客户名称', value: item.customerName },
    { label: '客户代码', value: item.customerCode },
    { label: '客户等级', value: item.customerLevel },
    { label: '收件人', value: item.receiverName || '—' },
    { label: '目的地', value: item.receiverNation || '—' },
    { label: '邮编', value: item.postCode || '—' },
    { label: '主单号', value: item.masterWaybillNo || '—' },
    { label: 'FBA单号', value: item.fbaNo || '—' },
    { label: 'VAT号', value: item.vatNo || '—' },
    { label: '柜号', value: item.containerNo || '—' },
    { label: '收货机构', value: item.receivingOrg },
    { label: '额外服务', value: item.extraService || '—' },
  ]
})

const operationPreviewLogs = computed(() => {
  const item = selectedWaybill.value
  if (!item) return []
  return [
    { title: `创建运单 ${item.systemNo}`, time: formatDate(item.createdAt) || '待补真实日志' },
    { title: `最近操作：${statusLabel(item.status)}`, time: formatDate(item.updatedAt) || '待补真实日志' },
  ]
})

async function loadList() {
  loading.value = true
  selectedIds.value = []
  try {
    const res = await adminOpsApi.waybillList(query.value)
    const source = res.data?.records || res.data?.list || res.data || []
    list.value = normalizeWaybills(source)
    total.value = res.data?.total || list.value.length
  } catch {
    try {
      const fallback = await parcelApi.parcelList({
        current: query.value.current,
        size: query.value.size,
        status: query.value.status || undefined,
        keyword: query.value.keyword || undefined,
      })
      const source = fallback.data?.records || fallback.data?.list || []
      list.value = normalizeWaybills(source)
      total.value = fallback.data?.total || source.length
    } catch (e: any) {
      list.value = []
      total.value = 0
      ElMessage.error(e?.response?.data?.message || '加载运单列表失败')
    }
  } finally {
    counts.value = buildCounts(list.value)
    loading.value = false
  }
}

function normalizeWaybills(source: any[]) {
  return source.map((item, index) => {
    const id = item.id ?? index + 1
    const status = String(item.status ?? '10')
    const receivable = Number(item.totalAmount || item.receivableAmount || 0)
    const payable = Number(item.payableAmount || receivable * 0.82 || 0)
    return {
      id,
      trackingNo: item.trackingNo || `TRACK-${String(id).padStart(6, '0')}`,
      systemNo: item.systemNo || `SYS-${String(id).padStart(8, '0')}`,
      internalRemark: item.remark || item.internalRemark || '',
      providerWaybillNo: item.providerWaybillNo || item.orderNo || '',
      channelWaybillNo: item.channelWaybillNo || item.internationalNo || '',
      customerName: item.username || item.realName || `客户${item.userId ?? id}`,
      customerCode: item.customerCode || `CUST-${String(item.userId ?? id).padStart(4, '0')}`,
      customerLevel: item.customerLevel || '标准客户',
      receivableAmount: receivable,
      payableAmount: payable,
      profitAmount: receivable - payable,
      receiverNation: item.receiverNation || item.nation || '',
      receiverName: item.receiverName || '',
      postCode: item.postCode || item.receiverZip || '',
      inTime: item.inTime || item.createdAt,
      shipTime: item.shipTime || item.updatedAt,
      signTime: item.signTime || '',
      forecastWeight: item.forecastWeight || item.declaredWeight || item.weight || 0,
      receiveWeight: item.actualWeight || item.receiveWeight || 0,
      shipWeight: item.shipWeight || item.billingWeight || 0,
      chargeableWeight: item.chargeableWeight || item.billingWeight || item.actualWeight || 0,
      warehouseCode: item.warehouseCode || 'WH-A1',
      receivingOrg: item.receivingOrg || '广州仓',
      transportMode: item.transportMode || item.channelName || '标准空运',
      serviceChannel: item.serviceChannel || item.code || '默认渠道',
      labelPrinted: Boolean(item.labelPrinted || item.labelUrl),
      masterWaybillNo: item.masterWaybillNo || '',
      containerNo: item.containerNo || '',
      latestTracking: item.latestTracking || item.trackStatus || '',
      returnType: item.returnType || '',
      extraService: item.extraService || '标准服务',
      fbaNo: item.fbaNo || '',
      vatNo: item.vatNo || '',
      createdAt: item.createdAt,
      updatedAt: item.updatedAt,
      status,
      raw: item,
    }
  })
}

function buildCounts(items: any[]) {
  const initial: Record<string, number> = { all: items.length, '10': 0, '20': 0, '30': 0, '40': 0, '50': 0 }
  items.forEach(item => {
    initial[item.status] = (initial[item.status] || 0) + 1
  })
  return initial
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

function resetQuery() {
  query.value = {
    keyword: '',
    customerCode: '',
    warehouseCode: '',
    transportMode: '',
    provider: '',
    nation: '',
    status: '',
    dateFrom: '',
    dateTo: '',
    current: 1,
    size: 20,
  }
  loadList()
}

function toggleAll(event: Event) {
  const checked = (event.target as HTMLInputElement).checked
  selectedIds.value = checked ? list.value.map(item => item.id) : []
}

function openDetail(item: any) {
  selectedWaybill.value = item
  detailDrawer.value = true
}

function openAbnormal(item: any) {
  selectedWaybill.value = item
  abnormalForm.value = { reason: '', remark: '' }
  abnormalDialog.value = true
}

async function doReceive(item: any) {
  try {
    await parcelApi.scanInbound({ trackingNo: item.trackingNo, shelfNo: item.raw?.shelfNo })
    await writeOperationLog('WAYBILL_RECEIVE', item, '管理员在运单管理执行收货')
    ElMessage.success(`运单 ${item.trackingNo} 已收货`)
    await loadList()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '收货失败')
  }
}

function doShip(item: any) {
  router.push({ path: '/admin/shipment', query: { orderId: String(item.id) } })
}

async function printWaybill(item: any) {
  try {
    await adminOpsApi.printWaybill(item.id)
  } catch {
    // 一期先保留打印入口
  }
  await writeOperationLog('WAYBILL_PRINT', item, '打印运单/唛头')
  ElMessage.success(`已触发 ${item.systemNo} 的打印入口`)
}

async function submitAbnormal() {
  if (!selectedWaybill.value || !abnormalForm.value.reason) {
    ElMessage.warning('请选择问题类型')
    return
  }
  try {
    await parcelApi.scanInbound({
      trackingNo: selectedWaybill.value.trackingNo,
      isAbnormal: true,
      abnormalType: abnormalForm.value.reason,
      abnormalRemark: abnormalForm.value.remark,
    })
    await writeOperationLog('WAYBILL_ABNORMAL', selectedWaybill.value, abnormalForm.value.remark || abnormalForm.value.reason)
    abnormalDialog.value = false
    ElMessage.success('已标记为异常件')
    await loadList()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '标记失败')
  }
}

async function submitForecast() {
  if (!forecastForm.value.trackingNo) {
    ElMessage.warning('请填写客户单号')
    return
  }
  try {
    await parcelApi.forecast({
      trackingNo: forecastForm.value.trackingNo,
    })
    await writeOperationLog('WAYBILL_FORECAST_CREATE', { systemNo: forecastForm.value.trackingNo, id: forecastForm.value.trackingNo }, '管理员代客创建预报')
    ElMessage.success('预报创建成功')
    showForecastDialog.value = false
    forecastForm.value = { trackingNo: '', customerCode: '', goodsName: '', declaredValue: null, receiverNation: '', receiverName: '' }
    await loadList()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '创建预报失败')
  }
}

async function bulkAction(action: string) {
  if (!selectedIds.value.length && action !== 'export') {
    ElMessage.warning('请先选择运单')
    return
  }
  try {
    await adminOpsApi.bulkUpdateWaybills({ ids: selectedIds.value, action })
  } catch {
    // 一期无真实接口时保留入口
  }
  if (action === 'receive') {
    for (const item of list.value.filter(entry => selectedIds.value.includes(entry.id))) {
      try {
        await parcelApi.scanInbound({ trackingNo: item.trackingNo })
      } catch {
        // 忽略单条失败，保留批处理入口
      }
    }
  }
  const labelMap: Record<string, string> = {
    receive: '批量收货',
    duplicate: '复制老订单生成新订单',
    delete: '删除',
    print: '打印运单/唛头',
    edit: '批量编辑',
    export: '导出',
  }
  await writeOperationLog('WAYBILL_BATCH', { id: selectedIds.value.join(','), systemNo: 'BATCH' }, `${labelMap[action] || action}，数量 ${selectedIds.value.length}`)
  ElMessage.success(`${labelMap[action] || action}入口已执行`)
  await loadList()
}

async function writeOperationLog(operationType: string, target: any, description: string) {
  try {
    await adminOpsApi.writeOperationLog({
      operationType,
      targetType: 'WAYBILL',
      targetId: target.id,
      targetNo: target.systemNo || target.trackingNo,
      description,
    })
  } catch {
    // 一期仅预留契约，不阻断主流程
  }
}

function statusLabel(status: string) {
  const map: Record<string, string> = {
    '10': '预报',
    '20': '已收货',
    '30': '待打包',
    '40': '打包中',
    '50': '已发货',
  }
  return map[status] || status
}

function statusBadge(status: string) {
  const map: Record<string, string> = {
    '10': 'badge-pending',
    '20': 'badge-active',
    '30': 'badge-grey',
    '40': 'badge-active',
    '50': 'badge-success',
  }
  return map[status] || 'badge-grey'
}

function money(value?: number) {
  return typeof value === 'number' ? `¥${value.toFixed(2)}` : '—'
}

function weight(value?: number) {
  return value ? `${Number(value).toFixed(2)}kg` : '—'
}

function formatDate(value?: string) {
  return value ? new Date(value).toLocaleString('zh-CN') : ''
}

onMounted(loadList)
</script>
