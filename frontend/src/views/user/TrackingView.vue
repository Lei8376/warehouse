<template>
  <div class="p-10 max-w-4xl mx-auto animate-[fadeIn_0.3s_ease]">
    <header class="page-header">
      <h2 class="page-title">物流查询</h2>
      <p class="page-subtitle">实时追踪您包裹的物流状态</p>
    </header>

    <!-- Search -->
    <div class="card mb-8">
      <div class="flex gap-3">
        <div class="relative flex-1">
          <span class="material-symbols-outlined absolute left-4 top-1/2 -translate-y-1/2 text-outline">search</span>
          <input v-model="trackingNo" @keyup.enter="search" type="text" placeholder="输入运单号或快递单号"
            class="input-field pl-11" />
        </div>
        <button @click="search" :disabled="loading" class="btn-primary flex items-center gap-2 px-6">
          <span class="material-symbols-outlined text-base">track_changes</span>查询
        </button>
      </div>
    </div>

    <!-- Empty -->
    <div v-if="!result && !loading" class="text-center py-20">
      <div class="w-20 h-20 bg-primary/5 rounded-full flex items-center justify-center mx-auto mb-4">
        <span class="material-symbols-outlined text-4xl text-primary/40">local_shipping</span>
      </div>
      <p class="font-bold text-on-surface">输入运单号开始查询</p>
      <p class="text-sm text-outline mt-1">支持集运单号和国内快递单号</p>
    </div>

    <!-- Loading -->
    <div v-if="loading" class="text-center py-16">
      <span class="material-symbols-outlined text-4xl text-primary animate-spin block mb-3">progress_activity</span>
      <p class="text-outline">查询中...</p>
    </div>

    <!-- Result -->
    <div v-if="result" class="space-y-6">
      <!-- Order Info Card -->
      <div class="card">
        <div class="flex flex-col md:flex-row md:items-center justify-between gap-4">
          <div>
            <p class="text-xs text-outline uppercase tracking-wider mb-1">运单号</p>
            <p class="text-2xl font-black text-on-surface font-mono">{{ result.shipmentNo }}</p>
          </div>
          <span :class="['badge text-sm px-4 py-2', statusClass(result.status)]">
            {{ statusLabel(result.status) }}
          </span>
        </div>
        <div class="grid grid-cols-2 md:grid-cols-4 gap-4 mt-6">
          <div class="p-3 bg-surface-container-low rounded-xl">
            <p class="text-[10px] text-outline mb-1">目的地</p>
            <p class="font-bold text-sm text-on-surface">{{ result.destCountry || '—' }}</p>
          </div>
          <div class="p-3 bg-surface-container-low rounded-xl">
            <p class="text-[10px] text-outline mb-1">计费重</p>
            <p class="font-bold text-sm text-on-surface">{{ result.billingWeight ? result.billingWeight + ' kg' : '—' }}</p>
          </div>
          <div class="p-3 bg-surface-container-low rounded-xl">
            <p class="text-[10px] text-outline mb-1">运费</p>
            <p class="font-bold text-sm text-primary">{{ result.totalAmount ? '¥ ' + result.totalAmount : '—' }}</p>
          </div>
          <div class="p-3 bg-surface-container-low rounded-xl">
            <p class="text-[10px] text-outline mb-1">渠道</p>
            <p class="font-bold text-sm text-on-surface">{{ result.channelName || '—' }}</p>
          </div>
        </div>
      </div>

      <!-- Timeline -->
      <div class="card">
        <div class="section-label"><h3 class="section-title">物流轨迹</h3></div>
        <div v-if="!result.events?.length" class="text-center py-8 text-outline text-sm">暂无轨迹信息</div>
        <div class="relative pl-8 space-y-0">
          <div v-for="(event, i) in result.events" :key="i" class="relative pb-6 last:pb-0">
            <!-- Timeline Line -->
            <div v-if="(i as number) < (result.events.length as number) - 1"
              class="absolute left-[-20px] top-6 bottom-0 w-0.5 bg-surface-container-high"></div>
            <!-- Dot -->
            <div :class="['absolute left-[-26px] top-1.5 w-3 h-3 rounded-full border-2 border-white',
              i === 0 ? 'bg-primary shadow-sm shadow-primary/30' : 'bg-outline']"></div>
            <div :class="['p-4 rounded-2xl', i === 0 ? 'bg-primary/5 border border-primary/10' : 'bg-surface-container-low']">
              <p :class="['font-bold text-sm', i === 0 ? 'text-primary' : 'text-on-surface']">{{ event.description }}</p>
              <p class="text-xs text-outline mt-1">{{ event.location }} · {{ formatDate(event.eventTime) }}</p>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { trackingApi } from '@/api/tracking'

const route = useRoute()
const loading = ref(false)
const trackingNo = ref('')
const result = ref<any>(null)

onMounted(() => {
  if (route.query.no) {
    trackingNo.value = route.query.no as string
    search()
  }
})

async function search() {
  if (!trackingNo.value) return
  loading.value = true
  result.value = null
  try {
    const res = await trackingApi.query(trackingNo.value)
    result.value = res.data
  } catch (e: any) {
    ElMessage.error('未找到相关物流信息')
  } finally {
    loading.value = false
  }
}

function statusLabel(s: string) {
  const m: Record<string, string> = { PENDING: '待处理', IN_TRANSIT: '运输中', DELIVERED: '已签收', ABNORMAL: '异常' }
  return m[s] || s
}
function statusClass(s: string) {
  const m: Record<string, string> = { PENDING: 'badge-pending', IN_TRANSIT: 'badge-active', DELIVERED: 'badge-success', ABNORMAL: 'badge-error' }
  return m[s] || 'badge-grey'
}
function formatDate(d: string) {
  if (!d) return ''
  return new Date(d).toLocaleString('zh-CN', { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' })
}
</script>
