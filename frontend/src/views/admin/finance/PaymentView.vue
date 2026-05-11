<template>
  <div class="p-8 max-w-7xl mx-auto animate-[fadeIn_0.3s_ease]">
    <header class="page-header">
      <h2 class="page-title">付款记录</h2>
      <button class="btn-primary flex items-center gap-2 ml-auto">
        <span class="material-symbols-outlined text-base">add</span>新增付款
      </button>
    </header>

    <!-- 搜索 -->
    <div class="bg-surface-container-lowest rounded-2xl p-4 mb-5 grid grid-cols-2 md:grid-cols-4 gap-3 shadow-card">
      <input v-model="query.dateFrom" type="date" class="input-field h-9 text-sm" />
      <input v-model="query.dateTo" type="date" class="input-field h-9 text-sm" />
      <select v-model="query.provider" class="input-field h-9 text-sm">
        <option value="">请选择服务商</option>
        <option value="huomc">货满舱</option>
        <option value="chinapost">中国邮政</option>
      </select>
      <select v-model="query.bank" class="input-field h-9 text-sm">
        <option value="">请选择银行账号</option>
        <option value="wechat">微信收款</option>
        <option value="alipay">支付宝</option>
        <option value="bank">银行转账</option>
      </select>
      <input v-model="query.txId" type="text" class="input-field h-9 text-sm" placeholder="请输入交易号" />
      <input v-model="query.orderNo" type="text" class="input-field h-9 text-sm" placeholder="请输入运单号、主单号" />
      <div class="flex gap-2 col-span-2">
        <button @click="loadList" class="btn-primary h-9 flex-1 flex items-center justify-center gap-1.5">
          <span class="material-symbols-outlined text-sm">search</span>搜索
        </button>
        <button @click="resetQuery" class="btn-secondary h-9 px-4">重置</button>
        <button class="btn-secondary h-9 px-3 flex items-center gap-1">
          <span class="material-symbols-outlined text-sm">download</span>导出
        </button>
      </div>
    </div>

    <!-- 操作按钮 + 统计 -->
    <div class="flex gap-2 mb-4 items-center">
      <button class="btn-ghost h-9 px-3 text-sm text-error">退款</button>
      <button class="btn-ghost h-9 px-3 text-sm">退数</button>
      <div class="ml-auto flex items-center gap-3 text-sm">
        <span class="text-outline">付款金额合计：</span>
        <span class="font-black text-primary text-lg">CNY: {{ totalPayment.toFixed(2) }}</span>
        <span class="text-outline ml-4">可用金额合计：</span>
        <span class="font-black text-green-600">CNY: {{ availableBalance.toFixed(2) }}</span>
      </div>
    </div>

    <!-- 列表 -->
    <div class="bg-surface-container-lowest rounded-3xl shadow-card overflow-x-auto">
      <table class="data-table min-w-[800px]">
        <thead>
          <tr>
            <th class="w-8"><input type="checkbox" class="rounded" /></th>
            <th>No.</th>
            <th>创建日期</th>
            <th>服务商</th>
            <th>付款银行</th>
            <th>付款金额</th>
            <th>抹零</th>
            <th>可用金额</th>
            <th>已用金额</th>
            <th>交易号</th>
            <th>附件</th>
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
              <span class="material-symbols-outlined text-5xl block mx-auto mb-3 text-primary/20">account_balance</span>
              <p class="text-outline text-sm">暂无付款记录</p>
            </td>
          </tr>
          <tr v-for="(item, idx) in list" :key="item.id">
            <td><input type="checkbox" class="rounded" /></td>
            <td class="text-sm font-bold">{{ idx + 1 }}</td>
            <td>
              <p class="text-sm">{{ formatDate(item.createdAt) }}</p>
              <p class="text-[10px] text-outline">{{ formatTime(item.createdAt) }}</p>
            </td>
            <td class="text-sm font-bold text-on-surface">{{ item.provider }}</td>
            <td class="text-sm text-on-surface-variant">{{ item.bank || '微信收款' }}</td>
            <td>
              <p class="font-bold text-on-surface">{{ item.amount?.toFixed(2) }}</p>
              <p class="text-[10px] text-outline">CNY</p>
            </td>
            <td class="text-sm text-on-surface-variant">
              <button class="text-primary text-xs hover:underline">-</button>
            </td>
            <td class="font-bold text-green-600 text-sm">{{ item.available?.toFixed(2) || '0.00' }}</td>
            <td class="text-sm text-outline">0.00</td>
            <td class="font-mono text-xs text-on-surface-variant max-w-28 truncate">{{ item.txId }}</td>
            <td class="text-xs text-outline">—</td>
          </tr>
        </tbody>
      </table>
      <div class="flex items-center justify-between px-5 py-4 border-t border-surface-container-low">
        <p class="text-xs text-outline">共 {{ total }} 条</p>
        <div class="flex items-center gap-1">
          <button @click="changePage(query.current-1)" :disabled="query.current<=1"
            class="w-8 h-8 rounded-lg flex items-center justify-center text-outline hover:bg-surface-container disabled:opacity-30">
            <span class="material-symbols-outlined text-sm">chevron_left</span>
          </button>
          <span class="text-sm font-bold px-2">{{ query.current }}</span>
          <button @click="changePage(query.current+1)" :disabled="query.current*query.size>=total"
            class="w-8 h-8 rounded-lg flex items-center justify-center text-outline hover:bg-surface-container disabled:opacity-30">
            <span class="material-symbols-outlined text-sm">chevron_right</span>
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'

const loading = ref(false)
const list = ref<any[]>([])
const total = ref(0)
const query = ref({ provider: '', bank: '', txId: '', orderNo: '', dateFrom: '', dateTo: '', current: 1, size: 10 })

const totalPayment = computed(() => list.value.reduce((s, i) => s + (i.amount || 0), 0))
const availableBalance = computed(() => list.value.reduce((s, i) => s + (i.available || 0), 0))

// 模拟数据（后端暂无付款接口）
async function loadList() {
  loading.value = true
  await new Promise(r => setTimeout(r, 200))
  list.value = [
    { id: 1, provider: '维斯特诺', bank: '微信收款', amount: 294.16, available: 294.16, txId: '6390901690059567359', createdAt: '2026-03-13T16:41:00' },
  ]
  total.value = 1
  loading.value = false
}
function changePage(p: number) { query.value.current = p; loadList() }
function resetQuery() { query.value = { provider: '', bank: '', txId: '', orderNo: '', dateFrom: '', dateTo: '', current: 1, size: 10 }; loadList() }
function formatDate(d: string) { return d ? new Date(d).toLocaleDateString('zh-CN', { month: '2-digit', day: '2-digit' }) : '' }
function formatTime(d: string) { return d ? new Date(d).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' }) : '' }

onMounted(loadList)
</script>
