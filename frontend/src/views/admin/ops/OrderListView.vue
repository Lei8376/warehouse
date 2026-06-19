<template>
  <div class="w-full p-4 md:p-6 animate-[fadeIn_0.3s_ease]">
    <header class="page-header mb-4">
      <h2 class="page-title">订单列表</h2>
      <p class="page-subtitle">订单管理工作台：拣货、打包、报价都在订单内完成，不再拆分独立模块。</p>
    </header>

    <div class="bg-surface-container-lowest rounded-2xl p-4 mb-4 shadow-card flex gap-2 flex-wrap">
      <input v-model="query.keyword" class="input-field h-10 text-sm w-72 max-w-full" placeholder="订单号/收件人/电话/地址" />
      <el-date-picker v-model="query.dateFrom" type="date" value-format="YYYY-MM-DD" placeholder="开始日期" class="!w-[180px]" />
      <el-date-picker v-model="query.dateTo" type="date" value-format="YYYY-MM-DD" placeholder="结束日期" class="!w-[180px]" />
      <button @click="loadList" class="btn-primary h-10 px-4">搜索</button>
      <button @click="resetQuery" class="btn-secondary h-10 px-4">重置</button>
      <button @click="batchExport" class="btn-secondary h-10 px-4">导出</button>
      <button @click="batchRemark" class="btn-secondary h-10 px-4">批量备注</button>
    </div>
    <div class="bg-surface-container-lowest rounded-2xl p-4 mb-4 shadow-card flex gap-2 flex-wrap">
      <button class="btn-primary h-10 px-4 rounded-xl text-sm font-bold flex items-center gap-2" @click="openTopCreate">
        <span class="material-symbols-outlined text-base">add</span>新增
      </button>
      <button class="h-10 px-4 rounded-xl text-sm font-bold bg-error text-white flex items-center gap-1.5 hover:bg-error/90 transition-colors" @click="batchDelete">
        <span class="material-symbols-outlined text-base">delete</span>批量删除
      </button>
      <button class="btn-secondary h-10 px-4 rounded-xl text-sm font-bold flex items-center gap-2" @click="batchChangeStatus(1)">
        <span class="material-symbols-outlined text-base">check_circle</span>批量改状态: 已拣货
      </button>
      <button class="btn-secondary h-10 px-4 rounded-xl text-sm font-bold flex items-center gap-2" @click="batchChangeStatus(0)">
        <span class="material-symbols-outlined text-base">radio_button_unchecked</span>批量改状态: 未拣货
      </button>
      <button class="btn-secondary h-10 px-4 rounded-xl text-sm font-bold flex items-center gap-2" @click="batchExport">
        <span class="material-symbols-outlined text-base">download</span>导出
      </button>
      <button class="btn-secondary h-10 px-4 rounded-xl text-sm font-bold flex items-center gap-2" @click="batchRemark">
        <span class="material-symbols-outlined text-base">edit_note</span>批量备注
      </button>
    </div>

    <div v-if="isPendingPickPage" class="bg-surface-container-lowest rounded-2xl p-4 mb-4 shadow-card">
      <div class="flex gap-3 items-center">
        <span class="material-symbols-outlined text-primary text-3xl">qr_code_scanner</span>
        <input
          v-model="pickScanNo"
          class="input-field h-12 text-base flex-1"
          placeholder="扫描/输入任意一个小包裹单号，自动打开对应待拣货订单"
          @keydown.enter.prevent="openPickByTrackingNo"
        />
        <button class="btn-primary h-12 px-6 rounded-xl text-sm font-bold" @click="openPickByTrackingNo">扫码拣货</button>
      </div>
      <p class="mt-2 text-xs text-outline">
        扫描订单下任意一个小包裹单号即可定位到整张打包订单，弹窗内会显示同一订单下的其他包裹。
      </p>
    </div>

    <div v-if="isPendingPackPage" class="bg-surface-container-lowest rounded-2xl p-4 mb-4 shadow-card">
      <div class="flex gap-3 items-center">
        <span class="material-symbols-outlined text-orange-500 text-3xl">qr_code_scanner</span>
        <input
          v-model="packScanNo"
          class="input-field h-12 text-base flex-1"
          placeholder="扫描/输入打包订单号，自动打开打包拍照"
          @keydown.enter.prevent="openPackByOrderNo"
        />
        <button class="h-12 px-6 rounded-xl text-sm font-bold bg-orange-500 text-white hover:bg-orange-600" @click="openPackByOrderNo">扫码打包</button>
      </div>
      <p class="mt-2 text-xs text-outline">
        扫描 PK 打包订单号后会自动打开对应订单，并进入打包拍照流程。
      </p>
    </div>

    <div class="bg-surface-container-lowest rounded-3xl shadow-card overflow-hidden">
      <table class="data-table w-full">
        <thead>
          <tr>
            <th class="w-8"><input type="checkbox" class="rounded" :checked="allSelected" @change="toggleAll" /></th>
            <th>订单信息</th>
            <th>用户信息</th>
            <th v-if="isPendingPickPage">小包裹明细</th>
            <th>拼邮名称</th>
            <th>收货信息</th>
            <th>转运信息</th>
            <th>费用信息/￥</th>
            <th>重量信息/kg</th>
            <th>备注</th>
            <th>时间</th>
            <th>图片</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="loading"><td :colspan="tableColspan" class="text-center py-10">加载中...</td></tr>
          <tr v-else-if="list.length === 0"><td :colspan="tableColspan" class="text-center py-10">当前无待拣货订单，可通过提交打包申请或手工新增创建</td></tr>
          <tr v-for="item in list" :key="item.id">
            <td><input v-model="selectedIds" type="checkbox" class="rounded" :value="item.id" /></td>
            <td class="text-xs">
              <p class="font-mono font-bold text-primary">{{ item.orderNo }}</p>
              <p>{{ item.orderType || '集运打包' }}</p>
              <p class="text-outline">状态: {{ statusText(item.status) }}</p>
              <button class="text-[11px] text-primary underline mt-1" @click="showMore(item)">查看详情</button>
            </td>
            <td class="text-xs">
              <p class="font-bold text-on-surface">{{ item.customerName || item.username || '-' }}</p>
              <p class="text-outline">用户名: {{ item.username || '-' }}</p>
              <p class="text-outline">客户代码: {{ item.customerCode || '-' }}</p>
              <p class="text-outline">UID: {{ item.userId || '-' }}</p>
            </td>
            <td v-if="isPendingPickPage" class="text-xs min-w-72">
              <div class="space-y-1">
                <el-tooltip placement="top" effect="dark">
                  <template #content>
                    <div class="space-y-1">
                      <div v-for="pkg in orderPackages(item)" :key="`tip-${pkg.parcelId || pkg.trackingNo}`">
                        {{ pkg.trackingNo || '-' }}
                      </div>
                    </div>
                  </template>
                  <p class="font-semibold cursor-help inline-block">共 {{ orderPackages(item).length || item.packageCount || 0 }} 个小包裹</p>
                </el-tooltip>
                <div v-for="pkg in orderPackages(item).slice(0, 5)" :key="pkg.parcelId || pkg.trackingNo" class="flex gap-2 items-center">
                  <span class="font-mono font-bold text-primary">{{ pkg.trackingNo || '-' }}</span>
                  <span class="text-outline">{{ pkg.shelfNo || '-' }}</span>
                  <el-tag size="small" :type="pkg.pickStatus === 1 ? 'success' : 'warning'">
                    {{ pkg.pickStatus === 1 ? '已拣货' : '未拣货' }}
                  </el-tag>
                </div>
                <p v-if="orderPackages(item).length > 5" class="text-outline">还有 {{ orderPackages(item).length - 5 }} 个包裹，点“拣货”查看</p>
              </div>
            </td>
            <td class="text-xs">
              <p>{{ item.orderType || '拼邮订单' }}</p>
              <p class="text-outline">客服: {{ item.csName || '-' }}</p>
              <p class="text-outline">仓库: {{ item.warehouseCode || '-' }}</p>
            </td>
            <td class="text-xs">
              <p>{{ item.receiverName || '-' }} / {{ item.receiverPhone || '-' }}</p>
              <p class="truncate max-w-64" :title="item.receiverAddress">{{ item.receiverAddress || '-' }}</p>
              <p class="text-outline">护照/邮编: {{ item.receiverPassport || '-' }} / {{ item.receiverPostCode || '-' }}</p>
            </td>
            <td class="text-xs">
              <p>渠道: {{ item.channelCode || '-' }}</p>
              <p>结算: {{ item.settlementMethod || '-' }}</p>
              <p>支付: {{ item.paymentStatus === 1 ? '已支付' : '待支付' }}</p>
            </td>
            <td class="text-xs">
              <p>应付: {{ money(item.payableAmount) }}</p>
              <p>实付: {{ money(item.paidAmount) }}</p>
              <p>补差: {{ money(item.balanceAmount) }}</p>
              <p>报价: {{ money(item.quoteAmount) }}</p>
            </td>
            <td class="text-xs">
              <p>计费重: {{ item.billingWeight || 0 }}</p>
              <p>件包数: {{ item.boxCount || 0 }}</p>
              <p>计费方式: {{ item.billingMethod || '-' }}</p>
            </td>
            <td class="text-xs max-w-52">
              <p class="truncate" :title="item.customerRemark || ''">客户: {{ item.customerRemark || '-' }}</p>
              <p class="truncate" :title="item.adminRemark || ''">后台: {{ item.adminRemark || '-' }}</p>
              <p class="truncate" :title="item.quoteRemark || ''">报价: {{ item.quoteRemark || '-' }}</p>
            </td>
            <td class="text-xs">
              <p>下单: {{ formatDate(item.createdAt) }}</p>
              <p>拣货: {{ formatDate(item.pickTime) }}</p>
              <p>打包: {{ formatDate(item.packTime) }}</p>
              <p>报价: {{ formatDate(item.quoteTime) }} / 支付: {{ formatDate(item.payTime) }}</p>
            </td>
            <td>
              <button class="text-xs px-2 py-1 rounded bg-surface-container" @click="openOrderFlowImages(item)">查看图片</button>
            </td>
            <td>
              <div class="flex gap-1 flex-wrap">
                <button v-if="item.status==='PENDING_PICK'" class="h-7 px-2 rounded-md text-xs font-bold bg-primary text-white hover:bg-primary/90" @click="openPick(item)">拣货</button>
                <button v-if="item.status==='PENDING_PACK'" class="h-7 px-2 rounded-md text-xs font-bold bg-orange-500 text-white hover:bg-orange-600" @click="openPack(item)">打包</button>
                <button v-if="item.status==='PENDING_QUOTE'" class="h-7 px-2 rounded-md text-xs font-bold bg-primary text-white hover:bg-primary/90" @click="openQuote(item)">报价</button>
                <button class="h-7 px-2 rounded-md text-xs bg-surface-container text-on-surface-variant hover:bg-surface-container-high" @click="openRowRemark(item)">备注</button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <OrderPickDialog
      v-model:visible="pickVisible"
      :order-id="currentOrderId"
      :initial-tracking-no="pickInitialTrackingNo"
      @done="loadList"
      @go-pack="openPackFromPick"
    />
    <OrderPickManageDialog
      v-model:visible="pickManageVisible"
      :order-id="currentOrderId"
      @done="loadList"
    />
    <OrderPackDialog v-model:visible="packVisible" :order-id="currentOrderId" :auto-start="packAutoStart" @done="loadList" />
    <OrderPackManageDialog v-model:visible="packManageVisible" :order-id="currentOrderId" @done="loadList" />
    <OrderQuoteDialog v-model:visible="quoteVisible" :order-id="currentOrderId" @done="loadList" />
    <OrderQuoteManageDialog v-model:visible="quoteManageVisible" :order-id="currentOrderId" @done="loadList" />
    <el-drawer v-model="detailVisible" :title="`订单详情：${detailItem?.orderNo || ''}`" size="40%">
      <div class="space-y-3 text-sm">
        <p><strong>客户：</strong>{{ detailItem?.customerName || '-' }} / {{ detailItem?.customerCode || '-' }}</p>
        <p><strong>客服：</strong>{{ detailItem?.csName || '-' }}</p>
        <p><strong>收件：</strong>{{ detailItem?.receiverName || '-' }} / {{ detailItem?.receiverPhone || '-' }}</p>
        <p><strong>地址：</strong>{{ detailItem?.receiverAddress || '-' }}</p>
        <p><strong>护照/邮编：</strong>{{ detailItem?.receiverPassport || '-' }} / {{ detailItem?.receiverPostCode || '-' }}</p>
        <p><strong>费用：</strong>应付 {{ money(detailItem?.payableAmount) }}，实付 {{ money(detailItem?.paidAmount) }}，补差 {{ money(detailItem?.balanceAmount) }}，报价 {{ money(detailItem?.quoteAmount) }}，最终 {{ money(detailItem?.finalAmount) }}</p>
        <p><strong>备注：</strong>客户 {{ detailItem?.customerRemark || '-' }}；后台 {{ detailItem?.adminRemark || '-' }}；报价 {{ detailItem?.quoteRemark || '-' }}</p>
        <div class="border border-surface-container rounded-xl p-3">
          <p class="font-semibold mb-2">包裹信息</p>
          <div v-if="detailItems.length" class="space-y-1 text-xs">
            <p v-for="x in detailItems" :key="x.itemId || x.trackingNo">
              {{ x.trackingNo || '-' }} / {{ x.goodsName || '-' }} / {{ x.itemWeight || 0 }}kg / {{ x.shelfNo || '-' }} / {{ x.pickStatus === 1 ? '已拣货' : '未拣货' }}
            </p>
          </div>
          <p v-else class="text-xs text-outline">暂无包裹信息</p>
        </div>
        <div class="border border-surface-container rounded-xl p-3">
          <p class="font-semibold mb-2">操作日志（最近20条）</p>
          <div v-if="detailLogs.length" class="space-y-1 text-xs">
            <p v-for="(x, idx) in detailLogs" :key="`${x.createdAt}-${x.operationType}-${idx}`">
              {{ x.createdAt || '-' }} | {{ x.operationType || '-' }} | {{ x.description || '-' }} | {{ x.operatorRole || '-' }}{{ x.operatorId ? `#${x.operatorId}` : '' }}
            </p>
          </div>
          <p v-else class="text-xs text-outline">暂无日志</p>
        </div>
        <div class="border border-surface-container rounded-xl p-3">
          <p class="font-semibold mb-2">备注记录</p>
          <div v-if="detailRemarkLogs.length" class="space-y-1 text-xs">
            <p v-for="(x, idx) in detailRemarkLogs" :key="`remark-${x.createdAt}-${idx}`">
              {{ x.createdAt || '-' }} | {{ x.description || '-' }} | {{ x.operatorRole || '-' }}{{ x.operatorId ? `#${x.operatorId}` : '' }}
            </p>
          </div>
          <p v-else class="text-xs text-outline">暂无备注</p>
        </div>
      </div>
    </el-drawer>
    <FlowImagesDialog v-model:visible="flowImagesVisible" :groups="flowImageGroups" :biz-no="flowBizNo" biz-type="ORDER" />
    <el-dialog v-model="manualCreateVisible" title="手工新增待拣货订单（MANUAL_CREATE）" width="980px">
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
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminOpsApi } from '@/api/adminOps'
import { userManageApi } from '@/api/userManage'
import OrderPickDialog from './components/OrderPickDialog.vue'
import OrderPickManageDialog from './components/OrderPickManageDialog.vue'
import OrderPackDialog from './components/OrderPackDialog.vue'
import OrderPackManageDialog from './components/OrderPackManageDialog.vue'
import OrderQuoteDialog from './components/OrderQuoteDialog.vue'
import OrderQuoteManageDialog from './components/OrderQuoteManageDialog.vue'
import FlowImagesDialog from './components/FlowImagesDialog.vue'

const loading = ref(false)
const route = useRoute()
const router = useRouter()
const list = ref<any[]>([])
const total = ref(0)
const selectedIds = ref<number[]>([])
const pickScanNo = ref('')
const packScanNo = ref('')
const currentOrderId = ref<number>()
const pickVisible = ref(false)
const pickInitialTrackingNo = ref('')
const pickManageVisible = ref(false)
const packVisible = ref(false)
const packAutoStart = ref(false)
const packManageVisible = ref(false)
const quoteVisible = ref(false)
const quoteManageVisible = ref(false)
const detailVisible = ref(false)
const detailItem = ref<any>(null)
const detailItems = ref<any[]>([])
const detailLogs = ref<any[]>([])
const detailRemarkLogs = computed(() =>
  detailLogs.value.filter((x: any) => String(x?.operationType || '').includes('REMARK') || String(x?.operationType || '').includes('MESSAGE'))
)
const manualCreateVisible = ref(false)
const flowImagesVisible = ref(false)
const flowImageGroups = ref<any[]>([])
const flowBizNo = ref('')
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

const query = ref({
  keyword: '',
  status: 'ALL',
  dateFrom: '',
  dateTo: '',
  current: 1,
  size: 20,
})

const isPendingPickPage = computed(() => query.value.status === 'PENDING_PICK')
const isPendingPackPage = computed(() => query.value.status === 'PENDING_PACK')
const tableColspan = computed(() => isPendingPickPage.value ? 13 : 12)

const tabs = [
  { label: '全部', value: 'ALL' },
  { label: '待拣货', value: 'PENDING_PICK' },
  { label: '待打包', value: 'PENDING_PACK' },
  { label: '待报价', value: 'PENDING_QUOTE' },
  { label: '待支付', value: 'PENDING_PAY' },
  { label: '待确认', value: 'PENDING_CONFIRM' },
  { label: '待发货', value: 'PENDING_SHIP' },
  { label: '已发货', value: 'SHIPPED' },
  { label: '已完成', value: 'COMPLETED' },
  { label: '已出库', value: 'OUTBOUND' },
  { label: '已取消', value: 'CANCELLED' },
  { label: '退款中', value: 'REFUNDING' },
  { label: '退款完成', value: 'REFUNDED' },
]

async function loadList() {
  loading.value = true
  try {
    const res = await adminOpsApi.orderList(query.value)
    list.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (e: any) {
    list.value = []
    total.value = 0
    ElMessage.error(e?.response?.data?.message || '加载订单列表失败')
  } finally {
    loading.value = false
  }
}

function statusText(status: string) {
  const map: Record<string, string> = {
    PENDING_PICK: '待拣货',
    PENDING_PACK: '待打包',
    PENDING_QUOTE: '待报价',
    PENDING_PAY: '待支付',
    PENDING_CONFIRM: '待确认',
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

function orderPackages(item: any) {
  return Array.isArray(item?.packages) ? item.packages : []
}

function openPick(item: any) {
  currentOrderId.value = item.id
  pickInitialTrackingNo.value = ''
  pickVisible.value = true
}
function openPickByOrderId(orderId: number, trackingNo?: string) {
  currentOrderId.value = orderId
  pickInitialTrackingNo.value = trackingNo || ''
  pickVisible.value = true
}
async function openPickByTrackingNo() {
  const trackingNo = pickScanNo.value.trim()
  if (!trackingNo) {
    ElMessage.warning('请先扫描或输入小包裹单号')
    return
  }
  try {
    const res = await adminOpsApi.orderList({
      current: 1,
      size: 10,
      status: 'PENDING_PICK',
      keyword: trackingNo,
    })
    const records = res.data?.records || []
    const matched = records.find((order: any) =>
      orderPackages(order).some((pkg: any) => String(pkg.trackingNo || '').trim().toLowerCase() === trackingNo.toLowerCase())
    ) || records[0]
    if (!matched?.id) {
      ElMessage.warning('未找到该包裹所属的待拣货订单')
      return
    }
    openPickByOrderId(matched.id, trackingNo)
  } finally {
    pickScanNo.value = ''
  }
}
function openPack(item: any) {
  currentOrderId.value = item.id
  packAutoStart.value = false
  packVisible.value = true
}
function openPackFromPick(orderId: number) {
  currentOrderId.value = orderId
  packAutoStart.value = true
  packVisible.value = true
}
async function openPackByOrderNo() {
  const orderNo = packScanNo.value.trim()
  if (!orderNo) {
    ElMessage.warning('请先扫描或输入打包订单号')
    return
  }
  try {
    const res = await adminOpsApi.orderList({
      current: 1,
      size: 10,
      status: 'PENDING_PACK',
      keyword: orderNo,
    })
    const records = res.data?.records || []
    const matched = records.find((order: any) => String(order.orderNo || '').trim().toLowerCase() === orderNo.toLowerCase()) || records[0]
    if (!matched?.id) {
      ElMessage.warning('未找到该待打包订单')
      return
    }
    currentOrderId.value = matched.id
    packAutoStart.value = true
    packVisible.value = true
  } finally {
    packScanNo.value = ''
  }
}
function openQuote(item: any) {
  currentOrderId.value = item.id
  quoteVisible.value = true
}
async function openOrderFlowImages(item: any) {
  const res = await adminOpsApi.orderFlowImages(item.id)
  flowImageGroups.value = res.data?.groups || []
  flowBizNo.value = item.orderNo || String(item.id)
  flowImagesVisible.value = true
}
async function showMore(item: any) {
  detailItem.value = item
  detailItems.value = []
  detailLogs.value = []
  try {
    const [pickRes, logRes] = await Promise.all([
      adminOpsApi.orderPickDetail(item.id),
      adminOpsApi.orderLogs(item.id),
    ])
    detailItems.value = pickRes.data?.items || []
    detailLogs.value = (logRes.data || []).slice(0, 20)
  } catch {
    detailItems.value = []
    detailLogs.value = []
  }
  detailVisible.value = true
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
    const res = await userManageApi.listUsers({ keyword, size: 20, role: 'USER' })
    userOptions.value = res.data?.records || []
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
  query.value.status = 'PENDING_PICK'
  await loadList()
  if (res.data) openPickByOrderId(Number(res.data))
}
async function batchDelete() {
  if (!selectedIds.value.length) {
    ElMessage.warning('请先勾选订单')
    return
  }
  try {
    await ElMessageBox.confirm(`确认批量删除 ${selectedIds.value.length} 个订单？`, '批量删除', { type: 'warning' })
    await adminOpsApi.orderBatchDelete({ ids: selectedIds.value })
    ElMessage.success('批量删除完成')
    selectedIds.value = []
    await loadList()
  } catch (e: any) {
    const msg = e?.response?.data?.message
    if (msg) ElMessage.error(msg)
  }
}
async function batchChangeStatus(pickStatus: number) {
  if (!selectedIds.value.length) {
    ElMessage.warning('请先勾选订单')
    return
  }
  for (const id of selectedIds.value) {
    const detail = await adminOpsApi.orderPickDetail(id)
    const ids = (detail.data?.items || []).map((x: any) => x.itemId)
    if (!ids.length) continue
    await adminOpsApi.orderPickBatchStatus(id, { itemIds: ids, pickStatus })
  }
  ElMessage.success('批量改状态完成')
  await loadList()
}
function formatDate(date?: string) {
  return date ? new Date(date).toLocaleString('zh-CN') : '-'
}

function resetQuery() {
  query.value = { keyword: '', status: 'ALL', dateFrom: '', dateTo: '', current: 1, size: 20 }
  router.replace({ path: '/admin/order-list' })
  loadList()
}

function syncStatusFromRoute() {
  const qStatus = route.query.status
  if (typeof qStatus === 'string' && tabs.some(tab => tab.value === qStatus)) {
    query.value.status = qStatus
  } else {
    query.value.status = 'ALL'
  }
  query.value.current = 1
}

watch(() => route.query.status, () => {
  syncStatusFromRoute()
  loadList()
})

watch(packVisible, (v) => {
  if (!v) packAutoStart.value = false
})

onMounted(() => {
  syncStatusFromRoute()
  loadList()
})
</script>
