<template>
  <div class="p-8 max-w-7xl mx-auto animate-[fadeIn_0.3s_ease]">
    <header class="page-header">
      <h2 class="page-title">收款记录</h2>
      <button class="btn-primary flex items-center gap-2 ml-auto">
        <span class="material-symbols-outlined text-base">add</span>新增收款
      </button>
    </header>

    <!-- 搜索区 -->
    <div class="bg-surface-container-lowest rounded-2xl p-4 mb-5 grid grid-cols-2 md:grid-cols-4 gap-3 shadow-card">
      <input v-model="query.dateFrom" type="date" class="input-field h-9 text-sm" placeholder="创建开始日期" />
      <input v-model="query.dateTo" type="date" class="input-field h-9 text-sm" placeholder="创建结束日期" />
      <input v-model="query.keyword" type="text" class="input-field h-9 text-sm" placeholder="支持客户名称、代码" />
      <select v-model="query.bank" class="input-field h-9 text-sm">
        <option value="">请选择银行账号</option>
        <option value="wechat">微信收款</option>
        <option value="alipay">支付宝</option>
        <option value="bank">银行转账</option>
      </select>
      <input v-model="query.txId" type="text" class="input-field h-9 text-sm" placeholder="请输入交易号" />
      <input v-model="query.orderNo" type="text" class="input-field h-9 text-sm" placeholder="请输入运单号" />
      <select v-model="query.staff" class="input-field h-9 text-sm">
        <option value="">请选择业务员</option>
      </select>
      <div class="flex gap-2">
        <button @click="loadList" class="btn-primary h-9 flex-1 flex items-center justify-center gap-1.5">
          <span class="material-symbols-outlined text-sm">search</span>搜索
        </button>
        <button @click="resetQuery" class="btn-secondary h-9 px-4">重置</button>
        <button class="btn-secondary h-9 px-3 flex items-center gap-1">
          <span class="material-symbols-outlined text-sm">download</span>导出
        </button>
      </div>
    </div>

    <!-- 状态 Tab -->
    <div class="flex gap-2 mb-4">
      <button v-for="tab in tabs" :key="tab.value ?? 'all'"
        @click="query.status = tab.value; loadList()"
        :class="['px-4 py-2 rounded-xl text-sm font-bold transition-all',
          query.status === tab.value ? 'bg-primary text-white shadow-primary-sm' : 'bg-surface-container text-on-surface-variant hover:bg-surface-container-high']">
        {{ tab.label }}
      </button>
      <div class="ml-auto flex items-center gap-3 text-sm">
        <span class="text-outline">收款金额合计：</span>
        <span class="font-black text-primary text-lg">CNY: {{ totalIncome.toFixed(2) }}</span>
        <span class="text-outline ml-4">可用金额合计：</span>
        <span class="font-black text-green-600">CNY: {{ availableBalance.toFixed(2) }}</span>
        <button class="btn-ghost h-8 px-3 text-xs">提现记录</button>
      </div>
    </div>

    <!-- 列表 -->
    <div class="bg-surface-container-lowest rounded-3xl shadow-card overflow-x-auto">
      <table class="data-table min-w-[900px]">
        <thead>
          <tr>
            <th class="w-8"><input type="checkbox" class="rounded" /></th>
            <th>No.</th>
            <th>创建日期</th>
            <th>客户</th>
            <th>业务员</th>
            <th>收款银行</th>
            <th>收款金额</th>
            <th>抹零</th>
            <th>可用金额</th>
            <th>已用金额</th>
            <th>交易号</th>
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
              <span class="material-symbols-outlined text-5xl block mx-auto mb-3 text-primary/20">payments</span>
              <p class="text-outline text-sm">暂无收款记录</p>
            </td>
          </tr>
          <tr v-for="(item, idx) in list" :key="item.id">
            <td><input type="checkbox" class="rounded" /></td>
            <td class="text-sm font-bold">{{ (query.current-1)*query.size + idx + 1 }}</td>
            <td>
              <p class="text-sm text-on-surface">{{ formatDate(item.createdAt) }}</p>
              <p class="text-[10px] text-outline">{{ formatTime(item.createdAt) }}</p>
            </td>
            <td>
              <p class="text-sm font-bold text-on-surface">{{ item.username }}</p>
              <p class="text-[10px] text-outline">{{ item.customerCode }}</p>
            </td>
            <td class="text-sm text-on-surface-variant">{{ item.staff || 'MJ' }}</td>
            <td class="text-sm text-on-surface-variant">{{ item.bank || '微信收款' }}</td>
            <td>
              <p class="font-bold text-on-surface text-sm">{{ item.amount?.toFixed(2) }}</p>
              <p class="text-[10px] text-outline">CNY</p>
            </td>
            <td class="text-sm text-on-surface-variant">
              <span v-if="item.rounding">- {{ item.rounding }}</span>
              <span v-else class="text-outline">—</span>
              <button class="text-primary ml-1 text-xs hover:underline">✏</button>
            </td>
            <td class="font-bold text-green-600 text-sm">{{ item.available?.toFixed(2) || '0.00' }}</td>
            <td class="text-sm text-on-surface-variant">{{ item.used?.toFixed(2) || '0.00' }}</td>
            <td class="font-mono text-xs text-on-surface-variant max-w-28 truncate">{{ item.txId }}</td>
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
          <span class="text-sm font-bold px-2">{{ query.current }} / {{ Math.ceil(total/query.size)||1 }}</span>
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
import request from '@/api/request'

const loading = ref(false)
const list = ref<any[]>([])
const total = ref(0)
const query = ref({ keyword: '', bank: '', txId: '', orderNo: '', staff: '', dateFrom: '', dateTo: '', status: undefined as string | undefined, current: 1, size: 10 })

const tabs = [
  { label: '待审核(0)', value: 'PENDING' },
  { label: '已审核(6)', value: 'APPROVED' },
  { label: '已退回(0)', value: 'REJECTED' },
]

const totalIncome = computed(() => list.value.reduce((s, i) => s + (i.amount || 0), 0))
const availableBalance = computed(() => list.value.reduce((s, i) => s + (i.available || 0), 0))

async function loadList() {
  loading.value = true
  try {
    const res = await request.get('/admin/finance/ledger', {
      params: { current: query.value.current, size: query.value.size }
    })
    list.value = (res.data?.records || res.data?.list || []).map((l: any) => ({
      id: l.id,
      username: l.agentId ? `货代${l.agentId}` : '—',
      amount: l.amount,
      available: l.amount,
      used: 0,
      txId: l.remark || '—',
      bank: '微信收款',
      createdAt: l.createdAt,
    }))
    total.value = res.data?.total || 0
  } catch {
    list.value = []
  } finally { loading.value = false }
}

function changePage(p: number) { query.value.current = p; loadList() }
function resetQuery() { query.value = { keyword: '', bank: '', txId: '', orderNo: '', staff: '', dateFrom: '', dateTo: '', status: undefined, current: 1, size: 10 }; loadList() }
function formatDate(d: string) { return d ? new Date(d).toLocaleDateString('zh-CN', { month: '2-digit', day: '2-digit' }) : '' }
function formatTime(d: string) { return d ? new Date(d).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' }) : '' }

onMounted(loadList)
</script>
