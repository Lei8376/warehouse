<template>
  <section class="mx-auto max-w-6xl p-4 md:p-6">
    <header class="page-header flex flex-wrap items-center justify-between gap-3">
      <div>
        <h2 class="page-title">财务流水</h2>
        <p class="page-subtitle">查询已生成的订单结算记录。</p>
      </div>
      <button type="button" class="btn-secondary px-4 py-2" :disabled="loading" @click="load">刷新</button>
    </header>
    <div class="card overflow-x-auto">
      <p v-if="loading" role="status">正在加载财务流水…</p>
      <p v-else-if="failed" role="alert">财务流水加载失败，请刷新。</p>
      <p v-else-if="!rows.length" class="text-outline">暂无财务流水。</p>
      <table v-else class="data-table whitespace-nowrap">
        <thead><tr><th>订单 ID</th><th>服务商运单</th><th>订单金额（元）</th><th>运费（元）</th><th>结算状态</th><th>记录时间</th></tr></thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id" data-detail @click="inspectEntry($event,row)" :class="{'is-selected': entry === row}" >
            <td>{{ row.orderId }}</td><td>{{ row.providerWaybillNo || '—' }}</td>
            <td>{{ row.totalAmount }}</td><td>{{ row.baseFreight }}</td>
            <td>{{ row.settleStatus === 1 ? '已结算' : '待结算' }}</td>
            <td>{{ row.createdAt?.replace('T', ' ') }}</td>
          </tr>
        </tbody>
      </table>
    </div>
    <el-pagination v-if="total > 20" v-model:current-page="page" :page-size="20" :total="total"
      layout="prev, pager, next" class="mt-4" @current-change="load" />
  </section>
  <AdminRecordDrawer :model-value="!!entry" @update:model-value="entry=null" title="收入详情"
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
    ['订单编号', row.orderId],
    ['服务商单号', row.providerWaybillNo],
    ['总金额', row.totalAmount],
    ['基础运费', row.baseFreight],
    ['结算状态', row.settleStatus === 1 ? '已结算' : '待结算'],
    ['创建时间', row.createdAt?.replace('T',' ')],
  ]
})

import { onMounted, ref } from 'vue'
import request from '@/api/request'

interface Ledger {
  id: number
  orderId: number
  providerWaybillNo?: string
  totalAmount: number
  baseFreight: number
  settleStatus: number
  createdAt?: string
}

const rows = ref<Ledger[]>([])
const page = ref(1)
const total = ref(0)
const loading = ref(false)
const failed = ref(false)

async function load() {
  loading.value = true
  failed.value = false
  try {
    const { data } = await request.get('/admin/finance/ledger', { params: { current: page.value, size: 20 } })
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
