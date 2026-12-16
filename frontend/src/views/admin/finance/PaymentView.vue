<template>
  <section class="mx-auto max-w-6xl p-4 md:p-6">
    <header class="page-header flex flex-wrap items-center justify-between gap-3">
      <div>
        <h2 class="page-title">财务付款记录</h2>
        <p class="page-subtitle">查看已登记打款的货代提现记录。</p>
      </div>
      <button type="button" class="btn-secondary px-4 py-2" :disabled="loading" @click="load">刷新</button>
    </header>
    <div class="card overflow-x-auto">
      <p v-if="loading" role="status">正在加载付款记录…</p>
      <p v-else-if="failed" role="alert">付款记录加载失败，请刷新。</p>
      <p v-else-if="!rows.length" class="text-outline">暂无已登记的财务付款。</p>
      <table v-else class="data-table whitespace-nowrap">
        <thead><tr><th>记录 ID</th><th>货代 ID</th><th>付款金额（元）</th><th>打款时间</th><th>凭证</th></tr></thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id" data-detail @click="inspectEntry($event,row)" :class="{'is-selected': entry === row}" >
            <td>{{ row.id }}</td><td>{{ row.agentId }}</td><td>{{ row.amount }}</td>
            <td>{{ row.remitTime?.replace('T', ' ') || '—' }}</td>
            <td><a v-if="/^https?:\/\//i.test(row.remitProof || '')" :href="row.remitProof" target="_blank" rel="noopener noreferrer" class="text-primary">查看凭证</a><span v-else>—</span></td>
          </tr>
        </tbody>
      </table>
    </div>
    <el-pagination v-if="total > 20" v-model:current-page="page" :page-size="20" :total="total"
      layout="prev, pager, next" class="mt-4" @current-change="load" />
  </section>
  <AdminRecordDrawer :model-value="!!entry" @update:model-value="entry=null" title="付款详情"
    :fields="entryFields" :rows="rows" :current="entry" @select="entry=$event" />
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
    ['记录编号', row.id],
    ['货代编号', row.agentId],
    ['金额', row.amount],
    ['付款时间', row.remitTime?.replace('T',' ')],
    ['付款凭证', row.remitProof],
  ]
})

import { onMounted, ref } from 'vue'
import request from '@/api/request'

interface Payment {
  id: number
  agentId: number
  amount: number
  remitTime?: string
  remitProof?: string
}

const rows = ref<Payment[]>([])
const page = ref(1)
const total = ref(0)
const loading = ref(false)
const failed = ref(false)

async function load() {
  loading.value = true
  failed.value = false
  try {
    const { data } = await request.get('/admin/finance/withdraw/list', { params: { status: 3, current: page.value, size: 20 } })
    rows.value = data.records
    total.value = data.total
  } catch {
    failed.value = true
  } finally {
    loading.value = false
  }
}
onMounted(load)
</script>
