<template>
  <div class="w-full px-4">
    <header class="mb-8">
      <h2 class="text-3xl font-bold tracking-tight text-on-surface mb-1">我的运单</h2>
      <p class="text-on-surface-variant">管理您的所有集运包裹与运单</p>
    </header>

    <!-- Status Tabs -->
    <div class="flex gap-6 mb-8 border-b border-outline-variant/20 overflow-x-auto whitespace-nowrap">
      <button
        v-for="tab in tabs"
        :key="tab.value"
        @click="activeTab = tab.value; loadData()"
        :class="activeTab === tab.value
          ? 'pb-4 text-sm font-bold text-primary border-b-2 border-primary'
          : 'pb-4 text-sm font-medium text-on-surface-variant hover:text-on-surface transition-all'"
      >
        {{ tab.label }}
        <span v-if="tab.count" class="ml-1.5 px-1.5 py-0.5 bg-primary/10 text-primary text-xs rounded-full font-bold">{{ tab.count }}</span>
      </button>
    </div>

    <!-- Loading skeleton -->
    <div v-if="loading" class="space-y-4">
      <div v-for="i in 3" :key="i" class="bg-surface-container-lowest rounded-xl p-6 animate-pulse">
        <div class="h-4 bg-surface-container-high rounded w-1/3 mb-4"></div>
        <div class="grid grid-cols-4 gap-4">
          <div class="h-8 bg-surface-container-high rounded" v-for="j in 4" :key="j"></div>
        </div>
      </div>
    </div>

    <!-- Order Cards -->
    <div v-else class="space-y-4">
      <div
        v-for="order in tableData"
        :key="order.id"
        class="bg-surface-container-lowest rounded-xl p-6 transition-all duration-300 hover:shadow-xl hover:shadow-slate-200/50 border border-transparent hover:border-outline-variant/30"
      >
        <div class="flex justify-between items-start mb-6">
          <div class="flex items-center gap-4">
            <div :class="['w-12 h-12 rounded-xl flex items-center justify-center', statusIconBg(order.status)]">
              <span class="material-symbols-outlined" :class="statusIconColor(order.status)">{{ statusIcon(order.status) }}</span>
            </div>
            <div>
              <h4 class="font-bold text-on-surface">{{ order.orderNo }}</h4>
              <p class="text-xs text-on-surface-variant mt-0.5">创建时间：{{ formatDate(order.createdAt) }}</p>
            </div>
          </div>
          <span :class="['px-3 py-1 rounded-full text-xs font-bold', statusBadge(order.status)]">
            {{ order.statusDesc || statusLabel(order.status) }}
          </span>
        </div>

        <div class="grid grid-cols-4 gap-6 mb-6">
          <div>
            <p class="text-[10px] uppercase tracking-wider text-on-surface-variant font-bold mb-1">渠道名称</p>
            <p class="text-sm font-semibold text-on-surface">{{ order.channelName || '—' }}</p>
          </div>
          <div>
            <p class="text-[10px] uppercase tracking-wider text-on-surface-variant font-bold mb-1">计费重量</p>
            <p class="text-sm font-semibold text-on-surface">{{ order.billingWeight ? order.billingWeight + ' KG' : '—' }}</p>
          </div>
          <div>
            <p class="text-[10px] uppercase tracking-wider text-on-surface-variant font-bold mb-1">包裹数量</p>
            <p class="text-sm font-semibold text-on-surface">{{ order.parcelIds?.length || order.parcelCount || 0 }} 件</p>
          </div>
          <div>
            <p class="text-[10px] uppercase tracking-wider text-on-surface-variant font-bold mb-1">总金额</p>
            <p :class="['text-lg font-black', order.totalAmount ? 'text-primary' : 'text-on-surface']">
              {{ order.totalAmount ? '¥' + order.totalAmount : '—' }}
            </p>
          </div>
        </div>

        <div class="flex justify-between items-center pt-4 border-t border-outline-variant/10">
          <button @click="viewTracking(order)" class="text-sm font-bold text-on-surface-variant hover:text-primary transition-colors flex items-center gap-1">
            <span class="material-symbols-outlined text-base">location_on</span> 物流轨迹
          </button>
          <div class="flex gap-3">
            <button
              v-if="order.status === 40"
              @click="handleCancel(order)"
              class="px-5 py-2 text-sm font-bold text-on-surface hover:bg-surface-container-high rounded-xl transition-all"
            >取消订单</button>
            <button
              v-if="order.status === 40"
              @click="handlePay(order)"
              :disabled="payingId === order.id"
              class="px-6 py-2 text-sm font-bold bg-primary text-white rounded-xl shadow-lg shadow-primary/20 hover:shadow-primary/40 active:scale-95 transition-all disabled:opacity-60"
            >立即支付</button>
            <button
              v-if="order.status !== 40"
              @click="viewDetail(order)"
              class="px-6 py-2 text-sm font-bold bg-surface-container-high text-on-surface rounded-xl transition-all hover:bg-surface-container-highest"
            >查看详情</button>
          </div>
        </div>
      </div>

      <div v-if="!loading && tableData.length === 0" class="text-center py-20">
        <div class="w-20 h-20 bg-surface-container-high rounded-full flex items-center justify-center mx-auto mb-4">
          <span class="material-symbols-outlined text-3xl text-on-surface-variant">inventory_2</span>
        </div>
        <p class="text-on-surface-variant font-medium">暂无运单记录</p>
        <router-link to="/user/parcels" class="mt-4 inline-block px-6 py-2.5 bg-primary text-white text-sm font-bold rounded-xl hover:bg-primary-container transition-all">
          立即预报包裹
        </router-link>
      </div>
    </div>

    <!-- Pagination -->
    <div v-if="total > size" class="flex justify-center mt-8 gap-2">
      <button @click="current--; loadData()" :disabled="current <= 1"
        class="px-4 py-2 bg-surface-container-lowest rounded-xl text-sm font-medium text-on-surface-variant hover:bg-surface-container-low disabled:opacity-40 transition-all">
        上一页
      </button>
      <span class="px-4 py-2 text-sm text-on-surface-variant">第 {{ current }} 页，共 {{ Math.ceil(total / size) }} 页</span>
      <button @click="current++; loadData()" :disabled="current >= Math.ceil(total / size)"
        class="px-4 py-2 bg-surface-container-lowest rounded-xl text-sm font-medium text-on-surface-variant hover:bg-surface-container-low disabled:opacity-40 transition-all">
        下一页
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/api/request'

const router = useRouter()
const route = useRoute()
const loading = ref(false)
const tableData = ref<any[]>([])
const total = ref(0)
const current = ref(1)
const size = ref(10)
const activeTab = ref<number | undefined>()
const payingId = ref<number | null>(null)

const tabs = [
  { label: '全部', value: undefined, count: 0 },
  { label: '待拣货', value: 10, count: 0 },
  { label: '待打包', value: 20, count: 0 },
  { label: '待报价', value: 30, count: 0 },
  { label: '待支付', value: 40, count: 0 },
  { label: '待发货', value: 60, count: 0 },
  { label: '已发货', value: 70, count: 0 },
  { label: '已完成', value: 80, count: 0 },
  { label: '已取消', value: 100, count: 0 },
]

async function loadData() {
  loading.value = true
  try {
    const res: any = await request.get('/user/order/list', {
      params: { current: current.value, size: size.value, status: activeTab.value }
    })
    tableData.value = res.data?.records || res.data || []
    total.value = res.data?.total || tableData.value.length
  } finally {
    loading.value = false
  }
}

async function handlePay(order: any) {
  payingId.value = order.id
  try {
    await request.post(`/user/order/${order.id}/pay`)
    ElMessage.success('支付成功')
    loadData()
  } finally {
    payingId.value = null
  }
}

async function handleCancel(order: any) {
  await ElMessageBox.confirm('确认取消该订单？包裹将恢复为已入库状态。', '确认取消', { type: 'warning' })
  await request.post(`/user/order/${order.id}/cancel`)
  ElMessage.success('订单已取消')
  loadData()
}

function viewTracking(order: any) {
  router.push(`/user/tracking?orderId=${order.id}`)
}

function viewDetail(_order: any) {
  ElMessage.info('详情功能开发中')
}

function statusLabel(status: number) {
  const map: Record<number, string> = { 10: '待拣货', 20: '待打包', 30: '待报价', 40: '待支付', 60: '待发货', 70: '已发货', 80: '已完成', 100: '已取消' }
  return map[status] || '未知'
}

function statusIcon(status: number) {
  const map: Record<number, string> = { 10: 'conveyor_belt', 20: 'inventory_2', 30: 'calculate', 40: 'payments', 60: 'outbound', 70: 'local_shipping', 80: 'check_circle', 100: 'cancel' }
  return map[status] || 'help'
}

function statusIconBg(status: number) {
  const map: Record<number, string> = { 10: 'bg-secondary-fixed', 20: 'bg-secondary-fixed', 30: 'bg-tertiary-fixed', 40: 'bg-error-container', 60: 'bg-tertiary-fixed', 70: 'bg-tertiary-fixed', 80: 'bg-green-100', 100: 'bg-surface-container-high' }
  return map[status] || 'bg-surface-container-high'
}

function statusIconColor(status: number) {
  const map: Record<number, string> = { 10: 'text-secondary', 20: 'text-secondary', 30: 'text-tertiary', 40: 'text-error', 60: 'text-tertiary', 70: 'text-tertiary', 80: 'text-green-600', 100: 'text-outline' }
  return map[status] || 'text-outline'
}

function statusBadge(status: number) {
  const map: Record<number, string> = {
    10: 'bg-secondary-container text-on-secondary-container',
    20: 'bg-secondary-container text-on-secondary-container',
    30: 'bg-tertiary-fixed text-tertiary',
    40: 'bg-error-container text-on-error-container',
    60: 'bg-tertiary-fixed text-tertiary',
    70: 'bg-tertiary-container text-white',
    80: 'bg-green-100 text-green-700',
    100: 'bg-surface-container-high text-on-surface-variant'
  }
  return map[status] || 'bg-surface-container text-on-surface-variant'
}

function formatDate(d: string) {
  return d ? new Date(d).toLocaleString('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }) : '—'
}

onMounted(() => {
  if (route.query.status) {
    activeTab.value = Number(route.query.status)
  }
  loadData()
})
</script>
