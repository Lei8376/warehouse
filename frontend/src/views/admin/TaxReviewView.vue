<template>
  <div class="p-8 max-w-7xl mx-auto animate-[fadeIn_0.3s_ease]">
    <header class="page-header">
      <h2 class="page-title">客户税号审核</h2>
      <div class="ml-auto flex gap-3">
        <button class="btn-secondary flex items-center gap-2">
          <span class="material-symbols-outlined text-base">download</span>下载模板
        </button>
        <button class="btn-primary flex items-center gap-2">
          <span class="material-symbols-outlined text-base">upload_file</span>批量导入
        </button>
        <button class="btn-primary flex items-center gap-2">
          <span class="material-symbols-outlined text-base">add</span>新增
        </button>
      </div>
    </header>

    <!-- 搜索 -->
    <div class="bg-surface-container-lowest rounded-2xl p-4 mb-5 flex flex-wrap gap-3 shadow-card">
      <input v-model="query.vat" type="text" placeholder="Vat、EORI..." class="input-field h-9 text-sm flex-1 min-w-40" />
      <select v-model="query.customerId" class="input-field h-9 text-sm flex-1 min-w-40">
        <option value="">支持名称、代码</option>
      </select>
      <input v-model="query.dateFrom" type="date" class="input-field h-9 text-sm" />
      <input v-model="query.dateTo" type="date" class="input-field h-9 text-sm" />
      <button @click="loadList" class="btn-primary h-9 px-6">搜索</button>
      <button @click="resetQuery" class="btn-secondary h-9 px-4">重置</button>
    </div>

    <!-- 状态 Tab -->
    <div class="flex gap-2 mb-5">
      <button v-for="tab in tabs" :key="tab.value ?? 'all'"
        @click="query.status = tab.value; loadList()"
        :class="['px-4 py-2 rounded-xl text-sm font-bold transition-all flex items-center gap-1.5',
          query.status === tab.value ? 'bg-primary text-white shadow-primary-sm' : 'bg-surface-container text-on-surface-variant hover:bg-surface-container-high']">
        {{ tab.label }}
        <span :class="['text-[10px] px-1.5 py-0.5 rounded-full', query.status === tab.value ? 'bg-white/20' : 'bg-surface-container-high text-outline']">
          {{ tab.count || 0 }}
        </span>
      </button>
    </div>

    <!-- 列表 -->
    <div class="bg-surface-container-lowest rounded-3xl shadow-card overflow-hidden">
      <table class="data-table">
        <thead>
          <tr>
            <th class="w-8"><input type="checkbox" class="rounded" /></th>
            <th>No.</th>
            <th>状态</th>
            <th>客户</th>
            <th>Vat</th>
            <th>EORI</th>
            <th>注册国</th>
            <th>注册公司</th>
            <th>创建时间</th>
            <th>审核时间</th>
            <th>审核人</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="loading">
            <td colspan="11" class="text-center py-16 text-outline">
              <span class="material-symbols-outlined animate-spin text-3xl block mx-auto mb-2">progress_activity</span>
            </td>
          </tr>
          <tr v-else-if="list.length === 0">
            <td colspan="11" class="text-center py-16">
              <span class="material-symbols-outlined text-5xl block mx-auto mb-3 text-primary/20">assignment_ind</span>
              <p class="text-outline text-sm">暂无税号审核记录</p>
            </td>
          </tr>
          <tr v-for="(item, idx) in list" :key="item.id" data-detail @click="inspectEntry($event,item)" :class="{'is-selected': entry === item}" >
            <td><input type="checkbox" class="rounded" /></td>
            <td class="text-sm font-bold">{{ idx + 1 }}</td>
            <td>
              <span :class="['badge', statusBadge(item.status)]">{{ statusLabel(item.status) }}</span>
            </td>
            <td class="text-sm font-bold text-on-surface">{{ item.customerName }}</td>
            <td class="font-mono text-sm text-primary">{{ item.vat || '—' }}</td>
            <td class="font-mono text-sm text-on-surface">{{ item.eori || '—' }}</td>
            <td class="text-sm text-on-surface-variant">{{ item.country }}</td>
            <td class="text-sm text-on-surface-variant max-w-32 truncate">{{ item.company || '—' }}</td>
            <td class="text-xs text-outline">{{ formatDate(item.createdAt) }}</td>
            <td class="text-xs text-outline">{{ formatDate(item.reviewedAt) }}</td>
            <td class="text-xs text-outline">{{ item.reviewer || '—' }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
  <AdminRecordDrawer :model-value="!!entry" @update:model-value="entry=null" title="税务审核详情"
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
    ['客户', row.customerName],
    ['审核状态', statusLabel(row.status)],
    ['国家', row.country],
    ['公司', row.company],
    ['VAT', row.vat],
    ['EORI', row.eori],
    ['提交时间', row.createdAt?.replace('T',' ')],
    ['审核时间', row.reviewedAt?.replace('T',' ')],
    ['审核人', row.reviewer],
  ]
})

import { ref, onMounted } from 'vue'

const loading = ref(false)
const list = ref<any[]>([])
const total = ref(0)
const query = ref({ vat: '', customerId: '', status: undefined as string | undefined, dateFrom: '', dateTo: '' })

const tabs = [
  { label: '所有税号', value: undefined, count: 0 },
  { label: '未审核', value: 'PENDING', count: 0 },
  { label: '已审核', value: 'APPROVED', count: 0 },
  { label: '已作废', value: 'INVALID', count: 0 },
]

function statusLabel(s: string) {
  const m: Record<string, string> = { PENDING: '未审核', APPROVED: '已审核', INVALID: '已作废' }
  return m[s] || s
}
function statusBadge(s: string) {
  const m: Record<string, string> = { PENDING: 'badge-pending', APPROVED: 'badge-success', INVALID: 'badge-grey' }
  return m[s] || 'badge-grey'
}
function formatDate(d: string) { return d ? new Date(d).toLocaleDateString('zh-CN') : '' }

async function loadList() {
  loading.value = true
  await new Promise(r => setTimeout(r, 200))
  list.value = []
  total.value = 0
  loading.value = false
}
function resetQuery() { query.value = { vat: '', customerId: '', status: undefined, dateFrom: '', dateTo: '' }; loadList() }
onMounted(loadList)
</script>
