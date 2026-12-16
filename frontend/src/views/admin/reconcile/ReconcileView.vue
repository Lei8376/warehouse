<template>
  <section class="mx-auto max-w-6xl p-4 md:p-6">
    <header class="page-header">
      <h2 class="page-title">服务商账单</h2>
      <p class="page-subtitle">查看账单、对账结果和运单差异。</p>
    </header>
    <div class="mb-4 flex gap-3">
      <select v-model="status" aria-label="账单状态" class="input-field" @change="page = 1; load()">
        <option value="">全部状态</option>
        <option v-for="(label, code) in statuses" :key="code" :value="code">{{ label }}</option>
      </select>
      <button type="button" class="btn-secondary px-4 py-2" :disabled="loading" @click="load">刷新</button>
    </div>
    <div class="card overflow-x-auto">
      <p v-if="loading" role="status">正在加载账单…</p>
      <p v-else-if="failed" role="alert">账单加载失败，请刷新。</p>
      <p v-else-if="!rows.length" class="text-outline">暂无服务商账单。</p>
      <table v-else class="data-table whitespace-nowrap">
        <thead><tr><th>账单号</th><th>服务商</th><th>账单周期</th><th>账单金额</th><th>差额</th><th>状态</th><th>操作</th></tr></thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id" data-detail @click="openBill(row)">
            <td>{{ row.billNo }}</td><td>{{ row.providerType }}</td><td>{{ row.billPeriod }}</td>
            <td>{{ row.totalAmount }} {{ row.currencyCode }}</td><td>{{ row.diffAmount ?? '—' }}</td>
            <td>{{ statuses[row.status] || '—' }}</td>
            <td @click.stop class="flex gap-2">

              <button v-if="row.status === 0" type="button" class="text-primary" :disabled="reconciling" @click="reconcile(row.id)">开始对账</button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <el-pagination v-if="total > 20" v-model:current-page="page" :page-size="20" :total="total"
      layout="prev, pager, next" class="mt-4" @current-change="load" />
    <el-drawer v-model="detailVisible" :title="'账单明细 · ' + (selected?.billNo || '')" size="min(720px, 94vw)">
      <p v-if="detailLoading" role="status">正在加载明细…</p>
      <p v-else-if="detailFailed" role="alert">明细加载失败。</p>
      <p v-else-if="!items.length">暂无运单明细。</p>
      <div v-else class="max-h-96 overflow-auto">
        <table class="data-table">
          <thead><tr><th>订单号</th><th>服务商运单</th><th>账单金额</th><th>差额</th></tr></thead>
          <tbody><tr v-for="item in items" :key="item.id">
            <td>{{ item.ourOrderNo || '—' }}</td><td>{{ item.providerWaybill || '—' }}</td>
            <td>{{ item.totalAmount }}</td><td>{{ item.diffAmount ?? '—' }}</td>
          </tr></tbody>
        </table>
      </div>
    </el-drawer>
  </section>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { reconcileApi } from '@/api/reconcile'

interface Bill {
  id: number
  billNo: string
  providerType: string
  billPeriod: string
  totalAmount: number
  currencyCode: string
  diffAmount?: number
  status: number
}
interface BillItem {
  id: number
  ourOrderNo?: string
  providerWaybill?: string
  totalAmount: number
  diffAmount?: number
}

const statuses: Record<number, string> = { 0: '待核对', 1: '核对中', 2: '已核对', 3: '有差异' }
const rows = ref<Bill[]>([])
const page = ref(1)
const total = ref(0)
const status = ref('')
const loading = ref(false)
const failed = ref(false)
const detailVisible = ref(false)
const detailLoading = ref(false)
const detailFailed = ref(false)
const reconciling = ref(false)
const selected = ref<Bill>()
const items = ref<BillItem[]>([])
let listRequest = 0

async function load() {
  const requestId = ++listRequest
  loading.value = true
  failed.value = false
  try {
    const { data } = await reconcileApi.billList({ current: page.value, size: 20, status: status.value || undefined })
    if (requestId !== listRequest) return
    rows.value = data.records
    total.value = data.total
  } catch {
    if (requestId === listRequest) failed.value = true
  } finally {
    if (requestId === listRequest) loading.value = false
  }
}

async function openBill(row: Bill) {
  selected.value = row
  detailVisible.value = true
  detailLoading.value = true
  detailFailed.value = false
  items.value = []
  try {
    const { data } = await reconcileApi.billItems(row.id)
    if (selected.value?.id === row.id) items.value = data ?? []
  } catch {
    if (selected.value?.id === row.id) detailFailed.value = true
  } finally {
    if (selected.value?.id === row.id) detailLoading.value = false
  }
}

async function reconcile(id: number) {
  if (reconciling.value) return
  reconciling.value = true
  try {
    await reconcileApi.reconcile(id)
    ElMessage.success('对账完成')
    await load()
  } catch {
    // The request layer displays the server error.
  } finally {
    reconciling.value = false
  }
}

onMounted(load)
</script>
