<template>
  <div class="p-10 max-w-6xl mx-auto animate-[fadeIn_0.3s_ease]">
    <header class="page-header">
      <h2 class="page-title">工作台</h2>
      <p class="page-subtitle">欢迎回来，{{ profile?.companyName || '货代' }}</p>
    </header>

    <!-- Profile Card -->
    <div v-if="profile" class="card mb-8 bg-gradient-to-br from-teal-500 to-teal-700 text-white">
      <div class="flex flex-col md:flex-row items-start md:items-center justify-between gap-6">
        <div class="flex items-center gap-5">
          <div class="w-16 h-16 bg-white/10 rounded-2xl flex items-center justify-center">
            <span class="material-symbols-outlined text-3xl icon-filled">business</span>
          </div>
          <div>
            <h3 class="text-2xl font-black">{{ profile.companyName }}</h3>
            <p class="text-teal-100 mt-0.5">{{ profile.contactName }} · {{ profile.contactPhone }}</p>
          </div>
        </div>
        <div class="flex flex-col items-end gap-2">
          <div class="px-4 py-2 bg-white/10 rounded-full text-sm font-bold">
            邀请码：<span class="font-mono tracking-wider ml-1">{{ profile.inviteCode }}</span>
          </div>
          <p class="text-teal-100 text-xs">结算费率：{{ profile.settlementRate }}%</p>
        </div>
      </div>
    </div>

    <!-- Stats -->
    <div class="grid grid-cols-2 md:grid-cols-4 gap-4 mb-8">
      <div v-for="s in stats" :key="s.label" class="stat-card">
        <div class="flex items-center justify-between mb-3">
          <span class="text-xs font-bold text-outline uppercase tracking-wide">{{ s.label }}</span>
          <span class="material-symbols-outlined text-teal-500 text-xl">{{ s.icon }}</span>
        </div>
        <p class="text-3xl font-black text-on-surface">{{ s.value }}</p>
      </div>
    </div>

    <!-- Recent Orders Table -->
    <div class="card">
      <div class="section-label mb-6"><h3 class="section-title">近期订单</h3></div>
      <div v-if="recentOrders.length === 0" class="text-center py-10 text-outline">暂无订单</div>
      <table v-else class="data-table">
        <thead><tr><th>运单号</th><th>用户</th><th>状态</th><th>金额</th><th>时间</th></tr></thead>
        <tbody>
          <tr v-for="o in recentOrders" :key="o.id">
            <td class="font-mono text-sm">{{ o.shipmentNo || '—' }}</td>
            <td class="text-sm">{{ o.username }}</td>
            <td><span :class="['badge', statusClass(o.status)]">{{ statusLabel(o.status) }}</span></td>
            <td class="font-bold text-teal-600">{{ o.totalAmount ? '¥' + o.totalAmount : '—' }}</td>
            <td class="text-xs text-outline">{{ formatDate(o.createdAt) }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { agentApi } from '@/api/agent'

const profile = ref<any>(null)
const recentOrders = ref<any[]>([])
const stats = ref([
  { label: '绑定用户', icon: 'group', value: '—' },
  { label: '本月订单', icon: 'shopping_bag', value: '—' },
  { label: '本月收益', icon: 'account_balance', value: '—' },
  { label: '待结算', icon: 'payments', value: '—' },
])

onMounted(async () => {
  try {
    const r = await agentApi.getProfile()
    profile.value = r.data
    stats.value[0].value = String(r.data?.userCount ?? '0')
  } catch {}
  try {
    const r = await agentApi.getOrders({ current: 1, size: 10 })
    recentOrders.value = r.data?.records || r.data?.list || []
    stats.value[1].value = String(recentOrders.value.length)
  } catch {}
})

function statusLabel(s: string) {
  const m: Record<string, string> = { PENDING: '待处理', IN_TRANSIT: '运输中', DELIVERED: '已签收' }
  return m[s] || s
}
function statusClass(s: string) {
  const m: Record<string, string> = { PENDING: 'badge-pending', IN_TRANSIT: 'badge-active', DELIVERED: 'badge-success' }
  return m[s] || 'badge-grey'
}
function formatDate(d: string) {
  if (!d) return '—'
  return new Date(d).toLocaleDateString('zh-CN', { month: 'short', day: 'numeric' })
}
</script>
