<template>
  <div class="p-10 max-w-7xl mx-auto animate-[fadeIn_0.3s_ease]">
    <!-- Header -->
    <header class="page-header">
      <h2 class="page-title">我的订单</h2>
      <p class="page-subtitle">管理和查询您的所有集运包裹</p>
    </header>

    <!-- Stats Row -->
    <div class="grid grid-cols-2 md:grid-cols-4 gap-4 mb-8">
      <div v-for="stat in stats" :key="stat.label" class="stat-card">
        <div class="flex items-center justify-between mb-3">
          <span class="text-xs font-bold text-outline uppercase tracking-wide">{{ stat.label }}</span>
          <span class="material-symbols-outlined text-primary text-xl">{{ stat.icon }}</span>
        </div>
        <p class="text-3xl font-black text-on-surface">{{ stat.value }}</p>
      </div>
    </div>

    <!-- Filter Bar -->
    <div class="flex flex-wrap items-center gap-3 mb-6">
      <div class="relative flex-1 min-w-48">
        <span class="material-symbols-outlined absolute left-4 top-1/2 -translate-y-1/2 text-outline text-lg">search</span>
        <input v-model="query.keyword" @input="debouncedLoad" type="text" placeholder="搜索运单号、备注..."
          class="input-field pl-11 h-10 text-sm" />
      </div>
      <select v-model="query.status" @change="loadList"
        class="input-field w-36 h-10 text-sm bg-surface-container-high">
        <option value="">全部状态</option>
        <option value="PENDING">待处理</option>
        <option value="IN_TRANSIT">运输中</option>
        <option value="DELIVERED">已签收</option>
        <option value="ABNORMAL">异常</option>
      </select>
      <button @click="loadList" class="btn-primary h-10 px-5 flex items-center gap-2">
        <span class="material-symbols-outlined text-base">refresh</span>刷新
      </button>
    </div>

    <!-- Table Card -->
    <div class="bg-surface-container-lowest rounded-3xl shadow-card overflow-hidden">
      <table class="data-table">
        <thead>
          <tr>
            <th>运单号</th><th>状态</th><th>计费重</th><th>运费</th><th>渠道</th><th>创建时间</th><th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="loading">
            <td colspan="7" class="text-center py-16 text-outline">
              <span class="material-symbols-outlined animate-spin text-3xl block mx-auto mb-2">progress_activity</span>加载中...
            </td>
          </tr>
          <tr v-else-if="list.length === 0">
            <td colspan="7" class="text-center py-16 text-outline">
              <span class="material-symbols-outlined text-4xl block mx-auto mb-2 text-primary/30">inventory_2</span>暂无订单数据
            </td>
          </tr>
          <tr v-for="order in list" :key="order.id">
            <td>
              <p class="font-bold text-on-surface font-mono text-sm">{{ order.shipmentNo || '待分配' }}</p>
              <p class="text-[10px] text-outline mt-0.5">ID: {{ order.id }}</p>
            </td>
            <td>
              <span :class="['badge', statusClass(order.status)]">{{ statusLabel(order.status) }}</span>
            </td>
            <td class="font-mono text-sm">{{ order.billingWeight ? order.billingWeight + ' kg' : '-' }}</td>
            <td class="font-bold text-primary">{{ order.totalAmount ? '¥ ' + order.totalAmount : '-' }}</td>
            <td class="text-sm text-on-surface-variant">{{ order.channelName || '-' }}</td>
            <td class="text-xs text-outline">{{ formatDate(order.createdAt) }}</td>
            <td>
              <button @click="viewTracking(order)" class="text-primary hover:underline text-xs font-bold">查轨迹</button>
            </td>
          </tr>
        </tbody>
      </table>

      <!-- Pagination -->
      <div class="flex items-center justify-between px-5 py-4 border-t border-surface-container-low">
        <p class="text-xs text-outline">共 {{ total }} 条</p>
        <div class="flex items-center gap-1">
          <button @click="changePage(query.page - 1)" :disabled="query.page <= 1"
            class="w-8 h-8 rounded-lg flex items-center justify-center text-outline hover:bg-surface-container disabled:opacity-30 transition-colors">
            <span class="material-symbols-outlined text-sm">chevron_left</span>
          </button>
          <span class="text-sm font-bold text-on-surface px-2">{{ query.page }} / {{ Math.ceil(total / query.size) || 1 }}</span>
          <button @click="changePage(query.page + 1)" :disabled="query.page >= Math.ceil(total / query.size)"
            class="w-8 h-8 rounded-lg flex items-center justify-center text-outline hover:bg-surface-container disabled:opacity-30 transition-colors">
            <span class="material-symbols-outlined text-sm">chevron_right</span>
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { orderApi } from '@/api/order'

const router = useRouter()
const loading = ref(false)
const list = ref<any[]>([])
const total = ref(0)
const query = ref({ keyword: '', status: '', page: 1, size: 15 })

const stats = ref([
  { label: '全部订单', icon: 'inventory_2', value: '—' },
  { label: '运输中', icon: 'local_shipping', value: '—' },
  { label: '已签收', icon: 'task_alt', value: '—' },
  { label: '异常件', icon: 'report_problem', value: '—' },
])

async function loadList() {
  loading.value = true
  try {
    const res = await orderApi.list(query.value)
    list.value = res.data?.records || res.data?.list || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

let debounceTimer: any
function debouncedLoad() {
  clearTimeout(debounceTimer)
  debounceTimer = setTimeout(loadList, 400)
}

function changePage(p: number) {
  query.value.page = p
  loadList()
}

function statusLabel(s: string) {
  const m: Record<string, string> = {
    PENDING: '待处理', IN_TRANSIT: '运输中', DELIVERED: '已签收', ABNORMAL: '异常'
  }
  return m[s] || s
}

function statusClass(s: string) {
  const m: Record<string, string> = {
    PENDING: 'badge-pending', IN_TRANSIT: 'badge-active', DELIVERED: 'badge-success', ABNORMAL: 'badge-error'
  }
  return m[s] || 'badge-grey'
}

function formatDate(d: string) {
  if (!d) return '-'
  return new Date(d).toLocaleDateString('zh-CN', { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' })
}

function viewTracking(order: any) {
  router.push({ path: '/user/tracking', query: { no: order.shipmentNo } })
}

onMounted(loadList)
</script>
