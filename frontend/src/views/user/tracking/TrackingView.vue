<template>
  <div class="max-w-4xl mx-auto">
    <header class="mb-8">
      <h2 class="text-3xl font-bold tracking-tight text-on-surface mb-1">物流轨迹</h2>
      <p class="text-on-surface-variant">实时查看您的包裹运输状态</p>
    </header>

    <!-- Summary Cards -->
    <div v-if="!selectedOrder" class="space-y-4">
      <div v-if="loading" class="space-y-4">
        <div v-for="i in 3" :key="i" class="bg-surface-container-lowest rounded-xl p-5 animate-pulse h-24"></div>
      </div>

      <div v-else-if="summary.length === 0" class="text-center py-20">
        <div class="w-20 h-20 bg-surface-container-high rounded-full flex items-center justify-center mx-auto mb-4">
          <span class="material-symbols-outlined text-3xl text-on-surface-variant">location_off</span>
        </div>
        <p class="text-on-surface-variant font-medium">暂无物流轨迹</p>
        <p class="text-xs text-on-surface-variant/60 mt-1">发货后轨迹将自动更新</p>
      </div>

      <div
        v-for="item in summary"
        :key="item.orderId"
        @click="viewDetail(item)"
        class="bg-surface-container-lowest rounded-xl p-5 cursor-pointer hover:shadow-lg hover:shadow-slate-200/50 transition-all border border-transparent hover:border-outline-variant/30 group"
      >
        <div class="flex items-start justify-between">
          <div class="flex items-center gap-3">
            <div class="w-10 h-10 bg-primary-fixed/50 rounded-xl flex items-center justify-center">
              <span class="material-symbols-outlined text-primary">local_shipping</span>
            </div>
            <div>
              <p class="font-bold text-on-surface text-sm">{{ item.orderNo }}</p>
              <p class="text-xs text-on-surface-variant mt-0.5">{{ item.shippingBoxes?.length > 1 ? item.shippingBoxes.length + ' 个成品箱' : item.shippingBoxes?.[0]?.trackNo || item.internationalNo || '待分配运单号' }}</p>
            </div>
          </div>
          <div class="text-right">
            <span :class="['px-2.5 py-1 rounded-full text-xs font-bold', trackStatusBadge(item.trackList?.[0]?.trackStatusCode)]">
              {{ item.trackList?.[0]?.trackContent || '待更新' }}
            </span>
            <p class="text-xs text-on-surface-variant mt-1.5">{{ formatDate(item.trackTime) }}</p>
          </div>
        </div>
        <div class="mt-3 flex items-center justify-between">
          <p class="text-xs text-on-surface-variant flex items-center gap-1">
            <span class="material-symbols-outlined text-xs">place</span>
            {{ item.trackArea || '—' }}
          </p>
          <span class="material-symbols-outlined text-on-surface-variant text-sm group-hover:text-primary transition-colors">chevron_right</span>
        </div>
      </div>
    </div>

    <!-- Detail Timeline View -->
    <div v-else>
      <div class="flex items-center gap-3 mb-6">
        <button @click="selectedOrder = null; tracks = []" class="flex items-center gap-1.5 px-4 py-2 bg-surface-container-low hover:bg-surface-container rounded-xl text-sm font-medium text-on-surface-variant transition-all">
          <span class="material-symbols-outlined text-sm">arrow_back</span> 返回列表
        </button>
        <div>
          <h3 class="font-bold text-on-surface">{{ selectedOrder.orderNo }}</h3>
          <p v-if="!selectedOrder.shippingBoxes?.length" class="text-xs text-on-surface-variant">{{ selectedOrder.internationalNo }}</p>
          <p v-for="box in selectedOrder.shippingBoxes" :key="box.boxNo" class="break-all text-xs text-on-surface-variant">
            {{ box.boxNo }} · {{ box.trackNo }}
          </p>
        </div>
        <button @click="syncTrack" :disabled="syncing" class="ml-auto flex items-center gap-1.5 px-4 py-2 bg-primary/10 hover:bg-primary/20 text-primary rounded-xl text-sm font-bold transition-all">
          <span :class="['material-symbols-outlined text-sm', syncing ? 'animate-spin' : '']">sync</span>
          {{ syncing ? '同步中' : '刷新轨迹' }}
        </button>
      </div>

      <div v-if="trackLoading" class="space-y-4">
        <div v-for="i in 4" :key="i" class="flex gap-4 animate-pulse">
          <div class="w-8 h-8 bg-surface-container-high rounded-full flex-shrink-0"></div>
          <div class="flex-1 bg-surface-container-lowest rounded-xl p-4 h-16"></div>
        </div>
      </div>

      <div v-else-if="tracks.length === 0" class="text-center py-12">
        <p class="text-on-surface-variant">暂无轨迹信息，请点击"刷新轨迹"获取最新状态</p>
      </div>

      <div v-else class="relative">
        <!-- Timeline line -->
        <div class="absolute left-4 top-4 bottom-4 w-0.5 bg-surface-container-high"></div>

        <div class="space-y-4">
          <div v-for="(track, idx) in tracks" :key="track.id" class="flex gap-4 relative">
            <div :class="['w-8 h-8 rounded-full flex items-center justify-center flex-shrink-0 z-10 border-2',
              idx === 0 ? 'bg-primary border-primary' : 'bg-surface-container-lowest border-surface-container-high']">
              <div :class="['w-2 h-2 rounded-full', idx === 0 ? 'bg-white' : 'bg-surface-container-high']"></div>
            </div>
            <div :class="['flex-1 bg-surface-container-lowest rounded-xl p-4 mb-1', idx === 0 ? 'ring-1 ring-primary/10' : '']">
              <div class="flex items-start justify-between mb-1">
                <p :class="['text-sm font-semibold', idx === 0 ? 'text-primary' : 'text-on-surface']">{{ track.trackContent }}</p>
                <span class="text-xs text-on-surface-variant ml-2 flex-shrink-0">{{ formatDate(track.trackTime) }}</span>
              </div>
              <p v-if="track.trackArea" class="text-xs text-on-surface-variant flex items-center gap-1">
                <span class="material-symbols-outlined text-xs">place</span>{{ track.trackArea }}
              </p>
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
const trackLoading = ref(false)
const syncing = ref(false)
const summary = ref<any[]>([])
const selectedOrder = ref<any>(null)
const tracks = ref<any[]>([])

async function loadSummary() {
  loading.value = true
  try {
    const res: any = await trackingApi.mySummary()
    summary.value = Array.isArray(res.data) ? res.data : []
  } finally {
    loading.value = false
  }
}

async function viewDetail(item: any) {
  selectedOrder.value = item
  tracks.value = []
  trackLoading.value = true
  try {
    const res: any = await trackingApi.byOrder(item.orderId)
    if (selectedOrder.value?.orderId !== item.orderId) return
    selectedOrder.value = res.data || item
    tracks.value = Array.isArray(res.data?.trackList) ? res.data.trackList : []
  } finally {
    if (selectedOrder.value?.orderId === item.orderId) trackLoading.value = false
  }
}

async function syncTrack() {
  if (!selectedOrder.value) return
  const orderId = selectedOrder.value.orderId
  syncing.value = true
  try {
    await trackingApi.syncByOrder(orderId)
    ElMessage.success('轨迹已刷新')
    if (selectedOrder.value?.orderId === orderId) await viewDetail(selectedOrder.value)
  } finally {
    syncing.value = false
  }
}

function trackStatusBadge(status: string) {
  const map: Record<string, string> = {
    ND: 'bg-secondary-container text-on-secondary-container',
    CC: 'bg-green-100 text-green-700',
    AC: 'bg-error-container text-on-error-container',
    AD: 'bg-error-container text-on-error-container',
    IN_TRANSIT: 'bg-secondary-container text-on-secondary-container',
    DELIVERED: 'bg-green-100 text-green-700',
    EXCEPTION: 'bg-error-container text-on-error-container',
  }
  return map[status] || 'bg-surface-container text-on-surface-variant'
}

function formatDate(d: string) {
  return d ? new Date(d).toLocaleString('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }) : '—'
}

onMounted(async () => {
  await loadSummary()
  const orderId = route.query.orderId
  if (orderId) {
    const item = summary.value.find(s => s.orderId === Number(orderId))
    if (item) viewDetail(item)
  }
})
</script>
