<template>
  <div class="p-10 max-w-7xl mx-auto animate-[fadeIn_0.3s_ease]">
    <header class="page-header">
      <h2 class="page-title">异常件管理</h2>
      <p class="page-subtitle">处理仓库中所有异常包裹，确保物流流转顺畅</p>
    </header>

    <!-- Stats -->
    <div class="grid grid-cols-2 md:grid-cols-4 gap-4 mb-8">
      <div v-for="s in stats" :key="s.label" class="stat-card">
        <div class="flex items-center justify-between mb-3">
          <span class="text-xs font-bold text-outline uppercase tracking-wide">{{ s.label }}</span>
          <span :class="['material-symbols-outlined text-xl', s.iconColor]">{{ s.icon }}</span>
        </div>
        <p class="text-3xl font-black text-on-surface">{{ s.value }}</p>
      </div>
    </div>

    <!-- Filter -->
    <div class="flex flex-wrap gap-3 mb-6">
      <div class="relative flex-1 min-w-48">
        <span class="material-symbols-outlined absolute left-4 top-1/2 -translate-y-1/2 text-outline text-lg">search</span>
        <input v-model="query.keyword" @input="debouncedLoad" type="text" placeholder="搜索单号、用户..."
          class="input-field pl-11 h-10 text-sm" />
      </div>
      <select v-model="query.status" @change="loadList" class="input-field w-36 h-10 text-sm">
        <option value="">全部状态</option>
        <option value="PENDING">待处理</option>
        <option value="PROCESSING">处理中</option>
        <option value="RESOLVED">已处理</option>
        <option value="RETURNED">已退件</option>
      </select>
    </div>

    <!-- Table -->
    <div class="bg-surface-container-lowest rounded-3xl shadow-card overflow-hidden">
      <table class="data-table">
        <thead>
          <tr><th>快递单号</th><th>用户</th><th>异常原因</th><th>状态</th><th>标记时间</th><th>操作</th></tr>
        </thead>
        <tbody>
          <tr v-if="loading">
            <td colspan="6" class="text-center py-16 text-outline">
              <span class="material-symbols-outlined animate-spin text-3xl block mx-auto mb-2">progress_activity</span>
            </td>
          </tr>
          <tr v-else-if="list.length === 0">
            <td colspan="6" class="text-center py-16">
              <span class="material-symbols-outlined text-4xl block mx-auto mb-2 text-green-400">check_circle</span>
              <p class="text-outline text-sm">暂无异常件</p>
            </td>
          </tr>
          <tr v-for="item in list" :key="item.id" data-detail @click="inspectEntry($event,item)" :class="{'is-selected': entry === item}" >
            <td class="font-mono text-sm font-bold text-on-surface">{{ item.trackingNo }}</td>
            <td class="text-sm">{{ item.username }}</td>
            <td>
              <p class="text-sm font-bold text-error">{{ item.abnormalReason }}</p>
              <p v-if="item.remark" class="text-xs text-outline mt-0.5 max-w-48 truncate">{{ item.remark }}</p>
            </td>
            <td><span :class="['badge', statusClass(item.abnormalStatus)]">{{ statusLabel(item.abnormalStatus) }}</span></td>
            <td class="text-xs text-outline">{{ formatDate(item.createdAt) }}</td>
            <td>
              <div class="flex items-center gap-1">
                <select @change="updateStatus(item, ($event.target as HTMLSelectElement).value)"
                  class="text-xs bg-surface-container rounded-lg px-2 py-1.5 outline-none border border-outline-variant/30">
                  <option value="">更新状态</option>
                  <option value="PROCESSING">处理中</option>
                  <option value="RESOLVED">已处理</option>
                  <option value="RETURNED">已退件</option>
                </select>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
  <AdminRecordDrawer :model-value="!!entry" @update:model-value="entry=null" title="异常详情"
    :fields="entryFields" :rows="list" :current="entry" @select="entry=$event" />
</template>

<script setup lang="ts">
import AdminRecordDrawer from '@/components/admin/AdminRecordDrawer.vue'
import { computed as deriveFields, ref as entryRef } from 'vue'
const entry = entryRef<any>(null)
function inspectEntry(event: MouseEvent, row: any) {
  if (!(event.target as Element).closest('button,input,select,textarea,a,label')) entry.value = row
}
const entryFields = deriveFields<[string, string | number | undefined][]>(() => {
  const row = entry.value
  if (!row) return []
  return [
    ['快递单号', row.trackingNo],
    ['客户', row.username],
    ['问题说明', row.abnormalReason],
    ['处理状态', statusLabel(row.abnormalStatus)],
    ['备注', row.remark],
    ['创建时间', row.createdAt?.replace('T',' ')],
  ]
})

import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/api/request'

const loading = ref(false)
const list = ref<any[]>([])
const query = ref({ keyword: '', status: '' })
const stats = ref([
  { label: '待处理', icon: 'pending', iconColor: 'text-error', value: '—' },
  { label: '处理中', icon: 'autorenew', iconColor: 'text-tertiary', value: '—' },
  { label: '已处理', icon: 'check_circle', iconColor: 'text-green-500', value: '—' },
  { label: '已退件', icon: 'undo', iconColor: 'text-outline', value: '—' },
])

async function loadList() {
  loading.value = true
  try {
    const res = await request.get('/admin/abnormal/list', { params: query.value })
    list.value = res.data?.list || res.data?.records || []
  } finally { loading.value = false }
}

async function updateStatus(item: any, newStatus: string) {
  if (!newStatus) return
  try {
    await request.put(`/admin/abnormal/${item.id}/status`, { status: newStatus })
    item.abnormalStatus = newStatus
    ElMessage.success('状态已更新')
  } catch { ElMessage.error('操作失败') }
}

let timer: any
function debouncedLoad() { clearTimeout(timer); timer = setTimeout(loadList, 400) }

function statusLabel(s: string) {
  const m: Record<string, string> = { PENDING: '待处理', PROCESSING: '处理中', RESOLVED: '已处理', RETURNED: '已退件' }
  return m[s] || s
}
function statusClass(s: string) {
  const m: Record<string, string> = { PENDING: 'badge-error', PROCESSING: 'badge-pending', RESOLVED: 'badge-success', RETURNED: 'badge-grey' }
  return m[s] || 'badge-grey'
}
function formatDate(d: string) {
  if (!d) return '—'
  return new Date(d).toLocaleDateString('zh-CN', { month: 'short', day: 'numeric' })
}

onMounted(loadList)
</script>
