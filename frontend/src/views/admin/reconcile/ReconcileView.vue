<template>
  <div class="p-10 max-w-6xl mx-auto animate-[fadeIn_0.3s_ease]">
    <header class="page-header flex items-start justify-between">
      <div>
        <h2 class="page-title">账单对账</h2>
        <p class="page-subtitle">导入服务商账单，自动核对运费差异</p>
      </div>
      <button @click="importDialog = true" class="btn-primary flex items-center gap-2">
        <span class="material-symbols-outlined text-base">upload_file</span>导入账单
      </button>
    </header>

    <!-- Summary Cards -->
    <div class="grid grid-cols-2 md:grid-cols-4 gap-4 mb-8">
      <div v-for="s in summary" :key="s.label" class="stat-card">
        <p class="text-[10px] text-outline uppercase tracking-wide mb-3">{{ s.label }}</p>
        <p :class="['text-2xl font-black', s.color || 'text-on-surface']">{{ s.value }}</p>
      </div>
    </div>

    <!-- Reconcile Table -->
    <div class="card">
      <div class="section-label mb-4">
        <h3 class="section-title">对账明细</h3>
        <div class="ml-auto flex gap-2">
          <select v-model="filterStatus" @change="loadList" class="input-field h-9 text-xs w-28">
            <option value="">全部</option>
            <option value="MATCHED">已匹配</option>
            <option value="DIFF">有差异</option>
            <option value="UNMATCHED">未匹配</option>
          </select>
        </div>
      </div>
      <div v-if="loading" class="text-center py-10 text-outline">
        <span class="material-symbols-outlined animate-spin text-3xl block mb-2">progress_activity</span>
      </div>
      <div v-else-if="list.length === 0" class="text-center py-14 text-outline">
        <span class="material-symbols-outlined text-4xl block mb-2 text-primary/30">receipt_long</span>
        暂无对账记录，请先导入账单
      </div>
      <table v-else class="data-table">
        <thead>
          <tr><th>运单号</th><th>用户收款</th><th>服务商应付</th><th>差异</th><th>状态</th><th>账单日期</th></tr>
        </thead>
        <tbody>
          <tr v-for="r in list" :key="r.id">
            <td class="font-mono text-sm">{{ r.shipmentNo }}</td>
            <td class="font-bold text-on-surface">¥{{ r.userPaid }}</td>
            <td class="font-bold text-on-surface">¥{{ r.providerBilled }}</td>
            <td>
              <span :class="['font-black', Number(r.diff) > 0 ? 'text-green-600' : Number(r.diff) < 0 ? 'text-error' : 'text-outline']">
                {{ Number(r.diff) > 0 ? '+' : '' }}¥{{ r.diff }}
              </span>
            </td>
            <td>
              <span :class="['badge', r.status === 'MATCHED' ? 'badge-success' : r.status === 'DIFF' ? 'badge-error' : 'badge-grey']">
                {{ ({'MATCHED': '已匹配', 'DIFF': '有差异', 'UNMATCHED': '未匹配'} as Record<string,string>)[r.status] || r.status }}
              </span>
            </td>
            <td class="text-xs text-outline">{{ formatDate(r.billDate) }}</td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- Import Dialog -->
    <div v-if="importDialog" class="fixed inset-0 bg-black/30 flex items-center justify-center z-50 p-4" @click.self="importDialog = false">
      <div class="bg-surface-container-lowest rounded-3xl p-8 w-full max-w-md shadow-primary-md">
        <h3 class="font-bold text-on-surface text-xl mb-6">导入服务商账单</h3>
        <div class="space-y-4">
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">服务商</label>
            <select v-model="importForm.provider" class="input-field">
              <option value="HUOMC">货满舱</option>
              <option value="CHINAPOST">中国邮政</option>
            </select>
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">账单文件 (CSV/Excel)</label>
            <div class="border-2 border-dashed border-outline-variant/40 rounded-xl p-8 text-center cursor-pointer hover:border-primary/40 transition-colors">
              <span class="material-symbols-outlined text-3xl text-outline block mb-2">cloud_upload</span>
              <p class="text-sm text-on-surface-variant">点击或拖拽文件至此处</p>
              <p class="text-xs text-outline mt-1">支持 .csv, .xlsx 格式</p>
            </div>
          </div>
          <div class="flex gap-3">
            <button @click="importDialog = false" class="btn-primary flex-1">开始导入</button>
            <button @click="importDialog = false" class="btn-secondary px-6">取消</button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import request from '@/api/request'

const loading = ref(false)
const importDialog = ref(false)
const filterStatus = ref('')
const list = ref<any[]>([])
const importForm = ref({ provider: 'HUOMC' })
const summary = ref([
  { label: '本期应收', value: '¥ —', color: 'text-primary' },
  { label: '服务商应付', value: '¥ —', color: 'text-on-surface' },
  { label: '差异合计', value: '¥ —', color: 'text-on-surface' },
  { label: '待核对单数', value: '—', color: 'text-tertiary' },
])

async function loadList() {
  loading.value = true
  try {
    const res = await request.get('/admin/reconcile/list', { params: { status: filterStatus.value } })
    list.value = res.data?.list || res.data?.records || []
  } finally { loading.value = false }
}

function formatDate(d: string) {
  if (!d) return '—'
  return new Date(d).toLocaleDateString('zh-CN', { month: 'short', day: 'numeric' })
}

onMounted(loadList)
</script>
