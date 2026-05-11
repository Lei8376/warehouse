<template>
  <div class="p-10 max-w-6xl mx-auto animate-[fadeIn_0.3s_ease]">
    <header class="page-header">
      <h2 class="page-title">用户订单</h2>
      <p class="page-subtitle">查看您名下所有用户的物流订单</p>
    </header>

    <!-- Filter -->
    <div class="flex flex-wrap gap-3 mb-6">
      <div class="relative flex-1 min-w-48">
        <span class="material-symbols-outlined absolute left-4 top-1/2 -translate-y-1/2 text-outline text-lg">search</span>
        <input v-model="query.keyword" @input="debouncedLoad" type="text" placeholder="搜索运单号、用户..."
          class="input-field pl-11 h-10 text-sm" />
      </div>
      <select v-model="query.status" @change="loadList" class="input-field w-36 h-10 text-sm">
        <option value="">全部状态</option>
        <option value="PENDING">待处理</option>
        <option value="IN_TRANSIT">运输中</option>
        <option value="DELIVERED">已签收</option>
      </select>
      <button @click="loadList" class="btn-primary h-10 px-5 flex items-center gap-1.5">
        <span class="material-symbols-outlined text-base">refresh</span>
      </button>
    </div>

    <!-- Table -->
    <div class="bg-surface-container-lowest rounded-3xl shadow-card overflow-hidden">
      <table class="data-table">
        <thead>
          <tr><th>运单号</th><th>用户</th><th>状态</th><th>计费重</th><th>总金额</th><th>渠道</th><th>时间</th></tr>
        </thead>
        <tbody>
          <tr v-if="loading">
            <td colspan="7" class="text-center py-16 text-outline">
              <span class="material-symbols-outlined animate-spin text-3xl block mx-auto mb-2">progress_activity</span>
            </td>
          </tr>
          <tr v-else-if="list.length === 0">
            <td colspan="7" class="text-center py-16 text-outline">暂无订单</td>
          </tr>
          <tr v-for="o in list" :key="o.id">
            <td class="font-mono text-sm font-bold">{{ o.shipmentNo || '—' }}</td>
            <td>
              <div class="flex items-center gap-2">
                <div class="w-7 h-7 bg-teal-100 rounded-full flex items-center justify-center">
                  <span class="text-xs font-bold text-teal-700">{{ o.username?.[0]?.toUpperCase() }}</span>
                </div>
                <span class="text-sm">{{ o.username }}</span>
              </div>
            </td>
            <td><span :class="['badge', statusClass(o.status)]">{{ statusLabel(o.status) }}</span></td>
            <td class="font-mono text-sm">{{ o.billingWeight ? o.billingWeight + ' kg' : '—' }}</td>
            <td class="font-bold text-teal-600">{{ o.totalAmount ? '¥' + o.totalAmount : '—' }}</td>
            <td class="text-sm text-on-surface-variant">{{ o.channelName || '—' }}</td>
            <td class="text-xs text-outline">{{ formatDate(o.createdAt) }}</td>
          </tr>
        </tbody>
      </table>
      <!-- Pagination -->
      <div class="flex items-center justify-between px-5 py-4 border-t border-surface-container-low">
        <p class="text-xs text-outline">共 {{ total }} 条</p>
        <div class="flex items-center gap-1">
          <button @click="changePage(query.page - 1)" :disabled="query.page <= 1"
            class="w-8 h-8 rounded-lg flex items-center justify-center text-outline hover:bg-surface-container disabled:opacity-30">
            <span class="material-symbols-outlined text-sm">chevron_left</span>
          </button>
          <span class="text-sm font-bold px-2">{{ query.page }}</span>
          <button @click="changePage(query.page + 1)" :disabled="query.page * query.size >= total"
            class="w-8 h-8 rounded-lg flex items-center justify-center text-outline hover:bg-surface-container disabled:opacity-30">
            <span class="material-symbols-outlined text-sm">chevron_right</span>
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { agentApi } from '@/api/agent'

const loading = ref(false)
const list = ref<any[]>([])
const total = ref(0)
const query = ref({ keyword: '', status: '', page: 1, size: 15 })

async function loadList() {
  loading.value = true
  try {
    const res = await agentApi.getOrders(query.value)
    list.value = res.data?.records || res.data?.list || []
    total.value = res.data?.total || 0
  } finally { loading.value = false }
}

let timer: any
function debouncedLoad() { clearTimeout(timer); timer = setTimeout(loadList, 400) }
function changePage(p: number) { query.value.page = p; loadList() }

function statusLabel(s: string) {
  return { PENDING: '待处理', IN_TRANSIT: '运输中', DELIVERED: '已签收' }[s] || s
}
function statusClass(s: string) {
  return { PENDING: 'badge-pending', IN_TRANSIT: 'badge-active', DELIVERED: 'badge-success' }[s] || 'badge-grey'
}
function formatDate(d: string) {
  if (!d) return '—'
  return new Date(d).toLocaleDateString('zh-CN', { month: 'short', day: 'numeric' })
}

onMounted(loadList)
</script>
