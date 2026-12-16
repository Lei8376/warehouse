<template>
  <div class="w-full p-4 md:p-6 pb-28">
    <header class="mb-4">
      <h2 class="text-2xl font-bold">我的包裹</h2>
      <p class="text-sm text-outline">选择已入库且无异常的包裹，提交集运并确认收件地址</p>
    </header>

    <div class="mb-3 flex flex-wrap gap-2">
      <button v-for="filter in statusFilters" :key="filter.label" type="button" :aria-pressed="status === filter.status"
        :class="['rounded-xl px-3 py-2 text-sm', status === filter.status ? 'bg-primary text-white' : 'bg-surface-container']"
        @click="changeStatus(filter.status)">{{ filter.label }}</button>
      <RouterLink to="/user/forecast" class="btn-secondary px-3 py-2 text-sm">预报新包裹</RouterLink>
    </div>

    <div class="bg-surface-container-lowest rounded-xl p-3 mb-3 shadow-card flex flex-wrap gap-2">
      <input v-model="keyword" class="input-field h-10 w-72 max-w-full" placeholder="筛选本页快递单号或仓库" aria-label="筛选本页包裹" />
      <select v-model="warehouse" class="input-field h-10 w-52">
        <option value="">全部仓库</option>
        <option v-for="w in warehouseOptions" :key="w" :value="w">{{ w }}</option>
      </select>
      <button class="btn-secondary h-10 px-4" @click="showHistory">退货与回库进度</button>
      <button class="btn-secondary h-10 px-4" @click="loadList">刷新列表</button>
      <button class="btn-secondary h-10 px-4" @click="resetQuery">重置</button>
    </div>

    <div class="space-y-2">
      <div v-for="item in filteredList" :key="item.id" class="bg-surface-container-lowest rounded-xl p-3 shadow-card">
        <div class="flex items-center justify-between gap-2">
          <div class="flex items-center gap-2">
            <input
              type="checkbox"
              class="rounded"
              :aria-label="'选择包裹 ' + item.trackingNo"
              :disabled="!canSelect(item)"
              :checked="selection.has(item.id)"
              @change="toggleOne(item.id, $event)"
            />
            <p class="font-mono font-bold text-primary">{{ item.trackingNo || '-' }}</p>
          </div>
          <button v-if="item.status === 20" type="button" class="btn-secondary h-7 px-2 text-xs" @click="returningParcelId = item.id; returnOpen = true">申请寄回</button>
          <button class="btn-secondary h-7 px-2 text-xs" @click="toggleDetails(item)">{{ item._expand ? '收起' : '详情与入库照片' }}</button>
        </div>
        <div class="mt-1 text-xs text-outline flex flex-wrap gap-2">
          <span>仓库：{{ item.warehouseCode || '待分配' }}</span>
          <span v-if="item.status === 20 && item.shelfNo">实际库位：{{ item.shelfNo }}
            <template v-if="item.preferredSlotCode && item.preferredSlotCode !== item.shelfNo">（原选 {{ item.preferredSlotCode }}）</template>
          </span>
          <span v-else-if="item.preferredSlotCode && (item.status === 5 || item.status === 10)">已选库位：{{ item.preferredSlotCode }}</span>
          <span>入库实重：{{ item.receiveWeight == null ? '未称重' : item.receiveWeight + ' kg' }}</span>
          <span>状态：{{ Number(item.isAbnormal) === 1 ? '异常待处理' : statusText(item.status) }}</span>
        </div>
        <div v-if="item._expand" class="mt-2 text-xs text-on-surface-variant">
          <p>物品：{{ item.goodsName || '-' }}</p>
          <p>备注：{{ item.remark || '-' }}</p>
          <p>入库时间：{{ formatDate(item.inTime) }}</p>
          <p v-if="item._loadingPhotos" role="status">读取入库照片中…</p>
          <p v-else-if="item._photoError">暂时无法读取入库照片，收起后可重试。</p>
          <p v-else-if="!item._photos?.length">暂无入库照片</p>
          <div v-else class="mt-2 flex flex-wrap gap-2">
            <el-image v-for="(photo, index) in item._photos" :key="index" :src="photo"
              :preview-src-list="item._photos" :initial-index="index" :preview-teleported="true"
              :alt="'入库照片 ' + (Number(index) + 1)" fit="cover" class="h-20 w-20 rounded-lg" />
          </div>
        </div>
      </div>
      <div v-if="!filteredList.length" class="text-sm text-outline bg-surface-container-lowest rounded-xl p-6 text-center">
        <p>{{ loading ? '正在读取包裹…' : failed ? '包裹加载失败' : list.length ? '本页没有符合筛选条件的包裹' : '当前状态暂无包裹' }}</p>
        <button v-if="failed" type="button" class="mt-2 text-primary" @click="loadList">重新加载</button>
      </div>
    </div>

    <el-pagination v-if="total > pageSize" v-model:current-page="current" class="mt-4"
      :page-size="pageSize" :total="total" layout="prev, pager, next" @current-change="loadList" />

    <div class="fixed left-0 right-0 bottom-14 z-30 md:bottom-0 md:left-64 bg-surface-container-lowest border-t border-surface-container p-3">
      <div class="max-w-5xl mx-auto flex items-center justify-between gap-3">
        <label class="text-sm flex items-center gap-2">
          <input type="checkbox" class="rounded" :disabled="!selectableIds.length" :checked="allChecked" @change="toggleAll($event)" />
          全选本页
        </label>
        <div class="text-sm">
          已选 {{ selection.size }} 件
          <button v-if="selection.size" type="button" class="ml-1 text-primary" @click="clearSelection">清空</button>
        </div>
        <button class="btn-primary h-10 px-4" :disabled="!selection.size" @click="goApply">申请集运</button>
      </div>
    </div>
    <CancelParcelDialog v-model="returnOpen" :parcel-id="returningParcelId" @done="onReturnRequested" />
    <el-dialog v-model="historyOpen" title="退货与回库进度" width="min(640px, 95vw)">
      <p v-if="historyError" role="alert">{{ historyError }}</p>
      <p v-if="!history.length && !historyError">暂无退货或回库记录。</p>
      <article v-for="row in history" :key="row.id" class="border-b py-3">
        <p class="font-mono">{{ row.trackingNo }} · {{ cancellationLabels[row.status] }}</p>
        <p v-if="row.orderNo">集运单 {{ row.orderNo }}</p>
        <p v-if="row.freight != null">退货运费 ¥{{ row.freight }}</p>
        <form v-if="row.status === 'AWAIT_PAYMENT'" class="mt-2 space-y-2" @submit.prevent="reportReturnPayment(row.id)">
          <p>请联系仓库获取线下付款方式，付款后填写凭证号。仓库核实到账后安排寄回。</p>
          <p v-if="row.customerPaymentReference">已提交 {{ row.customerPaymentReference }}，待核实。</p>
          <label class="block">付款凭证号 <input v-model.trim="paymentReferences[row.id]" class="input-field" required maxlength="100" /></label>
          <button class="btn-secondary" :disabled="reportingPayment">提交付款凭证</button>
        </form>
        <p v-if="row.returnTrackingNo">退货发货单号 {{ row.returnTrackingNo }}</p>
        <p v-if="row.repackNo">回库时分配的单号 {{ row.repackNo }}</p>
      </article>
      <div class="mt-3 flex items-center gap-3">
        <button class="btn-secondary" :disabled="historyPage === 1" @click="loadHistory(historyPage - 1)">上一页</button>
        <span>第 {{ historyPage }} 页</span>
        <button class="btn-secondary" :disabled="historyPage * 20 >= historyTotal" @click="loadHistory(historyPage + 1)">下一页</button>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import CancelParcelDialog from '@/components/returns/CancelParcelDialog.vue'
import { cancellationLabels, parcelCancellationApi } from '@/api/parcelCancellation'
import { parcelApi } from '@/api/parcel'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/store/auth'
import { MAX_PACK_PARCELS, readPackDraft, writePackDraft, type DraftParcel } from '../pack/packDraft'

const router = useRouter()
const route = useRoute()
const list = ref<any[]>([])
const returningParcelId = ref<number>()
const returnOpen = ref(false)
const historyOpen = ref(false)
const history = ref<any[]>([])
const historyPage = ref(1)
const historyTotal = ref(0)
const historyError = ref('')
const paymentReferences = ref<Record<number, string>>({})
const reportingPayment = ref(false)

async function reportReturnPayment(id: number) {
  if (reportingPayment.value || !paymentReferences.value[id]) return
  reportingPayment.value = true
  try {
    await parcelCancellationApi.reportPayment(id, paymentReferences.value[id])
    delete paymentReferences.value[id]
    ElMessage.success('已提交付款凭证，等待核实')
    await loadHistory(historyPage.value)
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '无法提交付款凭证')
  } finally {
    reportingPayment.value = false
  }
}

async function loadHistory(page: number) {
  historyError.value = ''
  try {
    const { data } = await parcelCancellationApi.mine(page)
    history.value = data.records
    historyPage.value = page
    historyTotal.value = data.total
  } catch {
    historyError.value = '无法读取处理进度，请重试'
  }
}

function showHistory() {
  historyOpen.value = true
  void loadHistory(1)
}

function onReturnRequested() {
  ElMessage.success('寄回申请已提交')
  void loadList()
  showHistory()
}
const userId = useAuthStore().userInfo?.userId ?? 0
const selection = ref(new Map(readPackDraft(userId).map(parcel => [parcel.id, parcel])))
const statusFilters: { label: string; status?: number }[] = [
  { label: '全部包裹' }, { label: '已入库', status: 20 }, { label: '待签收', status: 5 }, { label: '待入库', status: 10 },
]
const status = computed(() => {
  const raw = typeof route.query.status === 'string' ? Number(route.query.status) : NaN
  return Number.isInteger(raw) && raw >= 5 && raw <= 70 ? raw : undefined
})
const pageSize = 25
const current = ref(1)
const total = ref(0)
const loading = ref(false)
const failed = ref(false)
const keyword = ref('')
const warehouse = ref('')
let listRequest = 0
function canSelect(item: { status: number; isAbnormal?: number }) {
  return item.status === 20 && Number(item.isAbnormal ?? 0) === 0
}

const warehouseOptions = computed(() => [...new Set(list.value.map((x) => x.warehouseCode).filter(Boolean))] as string[])
const filteredList = computed(() => {
  return list.value.filter((x) => {
    const kw = keyword.value.trim().toLowerCase()
    const passKw = !kw || String(x.trackingNo || '').toLowerCase().includes(kw) || String(x.warehouseCode || '').toLowerCase().includes(kw)
    const passWh = !warehouse.value || x.warehouseCode === warehouse.value
    return passKw && passWh
  })
})
const selectableIds = computed(() => filteredList.value.filter(canSelect).map((x) => x.id))
const allChecked = computed(() => selectableIds.value.length > 0 && selectableIds.value.every(id => selection.value.has(id)))

function statusText(status?: number) {
  const map: Record<number, string> = { 5: '待签收', 10: '待入库', 20: '已入库', 25: '待拣货', 26: '退货处理中', 29: '待重新入库', 28: '已拣货', 30: '待打包', 40: '已打包', 45: '已出库', 50: '已发货', 60: '已退件', 70: '已取消' }
  return map[status || 0] || `状态${status ?? '-'}`
}
function formatDate(v?: string) {
  return v ? new Date(v).toLocaleString('zh-CN') : '-'
}
function changeStatus(value?: number) {
  void router.replace({ path: route.path, query: value ? { status: value } : {} })
}

async function loadList() {
  const request = ++listRequest
  loading.value = true
  failed.value = false
  try {
    const res = await parcelApi.myList({ current: current.value, size: pageSize, status: status.value })
    if (request !== listRequest) return
    list.value = (res.data?.records || []).map((item: any) => ({ ...item, _expand: false }))
    total.value = res.data?.total ?? 0
    warehouse.value = warehouseOptions.value.includes(warehouse.value) ? warehouse.value : ''
    for (const item of list.value) {
      if (!canSelect(item)) selection.value.delete(item.id)
    }
    const lastPage = Math.max(1, Math.ceil(total.value / pageSize))
    if (!list.value.length && current.value > lastPage) {
      current.value = lastPage
      await loadList()
    }
  } catch {
    if (request === listRequest) {
      list.value = []
      total.value = 0
      failed.value = true
    }
  } finally {
    if (request === listRequest) loading.value = false
  }
}
async function toggleDetails(item: any) {
  item._expand = !item._expand
  if (!item._expand || item._photos || item._loadingPhotos) return
  item._loadingPhotos = true
  item._photoError = false
  try {
    const response = await parcelApi.detail(item.id)
    const raw = response.data?.inboundImages
    let images: unknown
    try { images = typeof raw === 'string' ? JSON.parse(raw) : raw } catch { images = [] }
    item._photos = Array.isArray(images) ? images.filter(
      (image): image is string => typeof image === 'string' &&
        /^(https?:\/\/|data:image\/(?:jpeg|png|webp);base64,)/i.test(image),
    ) : []
  } catch {
    item._photoError = true
  } finally {
    item._loadingPhotos = false
  }
}
function addSelection(items: DraftParcel[]) {
  const additions = items.filter(item => !selection.value.has(item.id))
  if (selection.value.size + additions.length > MAX_PACK_PARCELS) {
    ElMessage.warning(`一次最多选择 ${MAX_PACK_PARCELS} 件包裹，请减少勾选数量`)
    return false
  }
  for (const { id, trackingNo, warehouseCode } of additions) {
    selection.value.set(id, { id, trackingNo, warehouseCode })
  }
  return true
}

function toggleOne(id: number, event: Event) {
  const input = event.target as HTMLInputElement
  if (!input.checked) {
    selection.value.delete(id)
    return
  }
  const item = list.value.find(row => row.id === id && canSelect(row))
  if (!item || !addSelection([item])) input.checked = false
}

function toggleAll(event: Event) {
  const input = event.target as HTMLInputElement
  if (input.checked) {
    if (!addSelection(filteredList.value.filter(canSelect))) input.checked = false
  } else {
    for (const id of selectableIds.value) selection.value.delete(id)
  }
}

function clearSelection() {
  selection.value.clear()
  writePackDraft(userId, [])
}

function resetQuery() {
  keyword.value = ''
  warehouse.value = ''
}

function goApply() {
  if (!selection.value.size) return
  writePackDraft(userId, Array.from(selection.value.values()))
  void router.push('/user/pack/apply')
}

watch(status, () => {
  current.value = 1
  resetQuery()
  void loadList()
}, { immediate: true })
</script>
