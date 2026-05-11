<template>
  <div>
    <header class="flex items-center justify-between mb-8">
      <div>
        <h2 class="text-3xl font-bold tracking-tight text-white mb-1">财务账单</h2>
        <p class="text-slate-400 text-sm">查看所有财务流水记录</p>
      </div>
    </header>

    <!-- Filters -->
    <div class="flex gap-3 mb-6">
      <select v-model="filterType" @change="loadData"
        class="px-4 py-2.5 bg-slate-800 border-0 rounded-xl text-sm text-slate-300 focus:ring-2 focus:ring-primary-container/40 outline-none">
        <option value="">全部类型</option>
        <option value="FREIGHT">运费</option>
        <option value="REFUND">退款</option>
        <option value="RECHARGE">充值</option>
      </select>
      <input v-model="searchNo" @keydown.enter="loadData" type="text" placeholder="搜索订单号..."
        class="px-4 py-2.5 bg-slate-800 border-0 rounded-xl text-sm text-slate-300 focus:ring-2 focus:ring-primary-container/40 outline-none w-56 placeholder:text-slate-500" />
      <button @click="loadData" class="px-4 py-2.5 bg-slate-700 text-slate-300 text-sm rounded-xl hover:bg-slate-600 transition-all">搜索</button>
    </div>

    <!-- Table -->
    <div class="bg-slate-800/50 rounded-2xl overflow-hidden">
      <table class="w-full">
        <thead>
          <tr class="border-b border-slate-700/50">
            <th v-for="col in columns" :key="col.key" class="px-5 py-3.5 text-left text-xs font-bold text-slate-400 uppercase tracking-wider">{{ col.label }}</th>
          </tr>
        </thead>
        <tbody class="divide-y divide-slate-700/30">
          <tr v-if="loading">
            <td :colspan="columns.length" class="px-5 py-12 text-center text-slate-500">
              <span class="material-symbols-outlined animate-spin text-2xl">progress_activity</span>
            </td>
          </tr>
          <tr v-else-if="tableData.length === 0">
            <td :colspan="columns.length" class="px-5 py-12 text-center text-slate-500">暂无数据</td>
          </tr>
          <tr v-for="row in tableData" :key="row.id" class="hover:bg-slate-700/30 transition-colors">
            <td class="px-5 py-4 text-xs text-slate-500">{{ row.id }}</td>
            <td class="px-5 py-4 font-mono text-xs text-slate-300">{{ row.orderNo || '—' }}</td>
            <td class="px-5 py-4 text-sm text-slate-300">{{ row.username || '—' }}</td>
            <td class="px-5 py-4 text-sm text-slate-400">{{ row.feeType || '—' }}</td>
            <td class="px-5 py-4 text-sm font-bold" :class="row.amount < 0 ? 'text-red-400' : 'text-green-400'">
              {{ row.amount > 0 ? '+' : '' }}¥{{ row.amount }}
            </td>
            <td class="px-5 py-4 text-xs text-slate-500">{{ formatDate(row.createdAt) }}</td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- Pagination -->
    <div class="flex justify-between items-center mt-5">
      <p class="text-xs text-slate-500">共 {{ total }} 条</p>
      <div class="flex gap-2">
        <button @click="current--; loadData()" :disabled="current <= 1"
          class="px-3 py-1.5 bg-slate-800 text-slate-400 text-xs rounded-lg disabled:opacity-40 hover:bg-slate-700 transition-all">上一页</button>
        <span class="px-3 py-1.5 text-xs text-slate-400">{{ current }} / {{ Math.ceil(total / size) || 1 }}</span>
        <button @click="current++; loadData()" :disabled="current >= Math.ceil(total / size)"
          class="px-3 py-1.5 bg-slate-800 text-slate-400 text-xs rounded-lg disabled:opacity-40 hover:bg-slate-700 transition-all">下一页</button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import request from '@/api/request'

const loading = ref(false)
const tableData = ref<any[]>([])
const total = ref(0)
const current = ref(1)
const size = ref(20)
const filterType = ref('')
const searchNo = ref('')

const columns = [
  { key: 'id', label: 'ID' },
  { key: 'orderNo', label: '订单号' },
  { key: 'username', label: '用户' },
  { key: 'feeType', label: '费用类型' },
  { key: 'amount', label: '金额' },
  { key: 'createdAt', label: '时间' },
]

async function loadData() {
  loading.value = true
  try {
    const res: any = await request.get('/admin/finance/ledger', {
      params: { current: current.value, size: size.value, feeType: filterType.value || undefined, orderNo: searchNo.value || undefined }
    })
    tableData.value = res.data?.records || res.data || []
    total.value = res.data?.total || tableData.value.length
  } finally {
    loading.value = false
  }
}

function formatDate(d: string) {
  return d ? new Date(d).toLocaleString('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }) : '—'
}

onMounted(loadData)
</script>
