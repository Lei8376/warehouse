<template>
  <div class="max-w-4xl mx-auto">
    <header class="mb-8">
      <h2 class="text-3xl font-bold tracking-tight text-on-surface mb-1">异常件中心</h2>
      <p class="text-on-surface-variant">查看并跟踪您的异常包裹处理进度</p>
    </header>

    <!-- Loading -->
    <div v-if="loading" class="space-y-4">
      <div v-for="i in 3" :key="i" class="bg-surface-container-lowest rounded-xl p-5 animate-pulse h-24"></div>
    </div>

    <!-- Empty -->
    <div v-else-if="list.length === 0" class="text-center py-20">
      <div class="w-20 h-20 bg-green-100 rounded-full flex items-center justify-center mx-auto mb-4">
        <span class="material-symbols-outlined text-3xl text-green-600">check_circle</span>
      </div>
      <h3 class="text-lg font-bold text-on-surface mb-1">暂无异常件</h3>
      <p class="text-on-surface-variant text-sm">您的所有包裹均处于正常状态</p>
    </div>

    <!-- List -->
    <div v-else class="space-y-4">
      <div
        v-for="ticket in list"
        :key="ticket.id"
        @click="viewDetail(ticket)"
        class="bg-surface-container-lowest rounded-xl p-5 cursor-pointer hover:shadow-lg hover:shadow-slate-200/50 transition-all border border-transparent hover:border-outline-variant/30"
      >
        <div class="flex items-start justify-between mb-3">
          <div class="flex items-center gap-3">
            <div class="w-10 h-10 bg-error-container/50 rounded-xl flex items-center justify-center">
              <span class="material-symbols-outlined text-error">warning</span>
            </div>
            <div>
              <p class="font-bold text-on-surface text-sm">{{ ticket.ticketNo }}</p>
              <p class="text-xs text-on-surface-variant mt-0.5">运单号：{{ ticket.trackingNo || '—' }}</p>
            </div>
          </div>
          <span :class="['px-2.5 py-1 rounded-full text-xs font-bold', statusBadge(ticket.status)]">
            {{ statusLabel(ticket.status) }}
          </span>
        </div>
        <div class="grid grid-cols-3 gap-3 mt-3">
          <div>
            <p class="text-[10px] uppercase tracking-wider text-on-surface-variant font-bold mb-1">异常类型</p>
            <p class="text-sm font-medium text-on-surface">{{ ticket.abnormalTypeName || '—' }}</p>
          </div>
          <div>
            <p class="text-[10px] uppercase tracking-wider text-on-surface-variant font-bold mb-1">处理结果</p>
            <p class="text-sm font-medium text-on-surface">{{ ticket.resolution || '处理中' }}</p>
          </div>
          <div>
            <p class="text-[10px] uppercase tracking-wider text-on-surface-variant font-bold mb-1">创建时间</p>
            <p class="text-sm font-medium text-on-surface">{{ formatDate(ticket.createdAt) }}</p>
          </div>
        </div>
      </div>
    </div>

    <!-- Detail Modal -->
    <Transition name="fade">
      <div v-if="detailVisible" class="fixed inset-0 z-50 flex items-center justify-center p-4">
        <div class="absolute inset-0 bg-black/20 backdrop-blur-sm" @click="detailVisible = false"></div>
        <div class="relative bg-surface-container-lowest rounded-2xl p-8 w-full max-w-lg shadow-2xl">
          <button @click="detailVisible = false" class="absolute top-4 right-4 text-outline hover:text-on-surface transition-colors">
            <span class="material-symbols-outlined">close</span>
          </button>
          <h3 class="text-xl font-bold text-on-surface mb-6">异常件详情</h3>
          <div v-if="selectedTicket" class="space-y-4">
            <div class="grid grid-cols-2 gap-4">
              <div v-for="field in detailFields" :key="field.key">
                <p class="text-xs font-bold text-on-surface-variant uppercase tracking-wider mb-1">{{ field.label }}</p>
                <p class="text-sm font-medium text-on-surface">{{ (selectedTicket as any)[field.key] || '—' }}</p>
              </div>
            </div>
            <div v-if="selectedTicket.description">
              <p class="text-xs font-bold text-on-surface-variant uppercase tracking-wider mb-1">异常描述</p>
              <p class="text-sm text-on-surface bg-surface-container-low rounded-xl p-3">{{ selectedTicket.description }}</p>
            </div>
            <div v-if="selectedTicket.resolution">
              <p class="text-xs font-bold text-on-surface-variant uppercase tracking-wider mb-1">处理记录</p>
              <p class="text-sm text-on-surface bg-surface-container-low rounded-xl p-3">{{ selectedTicket.resolution }}</p>
            </div>
          </div>
        </div>
      </div>
    </Transition>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { abnormalApi } from '@/api/abnormal'

const loading = ref(false)
const list = ref<any[]>([])
const detailVisible = ref(false)
const selectedTicket = ref<any>(null)

const detailFields = [
  { key: 'ticketNo', label: '工单编号' },
  { key: 'trackingNo', label: '运单号' },
  { key: 'abnormalTypeName', label: '异常类型' },
  { key: 'customerAction', label: '客户选择' },
  { key: 'createdAt', label: '创建时间' },
  { key: 'updatedAt', label: '更新时间' },
]

async function loadList() {
  loading.value = true
  try {
    const res: any = await abnormalApi.myList()
    list.value = Array.isArray(res.data) ? res.data : res.data?.records || []
  } finally {
    loading.value = false
  }
}

async function viewDetail(ticket: any) {
  selectedTicket.value = ticket
  detailVisible.value = true
  try {
    const res: any = await abnormalApi.myDetail(ticket.id)
    selectedTicket.value = res.data
  } catch {
    //
  }
}

function statusLabel(status: number) {
  const map: Record<number, string> = { 0: '待处理', 1: '确认中', 2: '已处理', 3: '已退件', 4: '已销单' }
  return map[status] ?? '未知'
}

function statusBadge(status: number) {
  const map: Record<number, string> = {
    0: 'bg-error-container text-on-error-container',
    1: 'bg-tertiary-fixed text-tertiary',
    2: 'bg-green-100 text-green-700',
    3: 'bg-secondary-container text-on-secondary-container',
    4: 'bg-surface-container-high text-on-surface-variant',
  }
  return map[status] || 'bg-surface-container text-on-surface-variant'
}

function formatDate(d: string) {
  return d ? new Date(d).toLocaleDateString('zh-CN') : '—'
}

onMounted(loadList)
</script>
