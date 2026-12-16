<template>
  <div>
    <header class="flex items-center justify-between mb-8">
      <div>
        <h2 class="text-3xl font-bold tracking-tight text-white mb-1">物流轨迹监控</h2>
        <p class="text-slate-400 text-sm">实时查询与同步所有发货订单的物流状态</p>
      </div>
      <button @click="handleBatchSync" :disabled="batchSyncing"
        class="flex items-center gap-2 px-5 py-2.5 bg-primary-container text-white text-sm font-bold rounded-xl hover:opacity-90 active:scale-95 transition-all disabled:opacity-60">
        <span :class="['material-symbols-outlined text-sm', batchSyncing ? 'animate-spin' : '']">sync</span>
        {{ batchSyncing ? '同步中...' : '全量批量同步' }}
      </button>
    </header>

    <!-- Search -->
    <div class="flex gap-3 mb-6">
      <div class="relative flex-1 max-w-xs">
        <span class="material-symbols-outlined absolute left-3 top-1/2 -translate-y-1/2 text-slate-400 text-sm">search</span>
        <input v-model="searchOrderId" type="text" placeholder="输入订单 ID 查询..."
          class="w-full pl-9 pr-4 py-2.5 bg-slate-800 border-0 rounded-xl text-sm text-slate-300 focus:ring-2 focus:ring-primary-container/40 outline-none placeholder:text-slate-500" />
      </div>
      <button @click="queryOrder" class="px-5 py-2.5 bg-primary-container text-white text-sm font-bold rounded-xl hover:opacity-90 transition-all">查询</button>
      <button @click="clearSearch" v-if="selectedOrderId" class="px-4 py-2.5 bg-slate-700 text-slate-300 text-sm rounded-xl hover:bg-slate-600 transition-all">清除</button>
    </div>

    <!-- Order Tracking Detail -->
    <div v-if="selectedOrderId">
      <div class="flex items-center gap-4 mb-6">
        <div class="flex-1 bg-slate-800 rounded-xl p-4">
          <p class="text-xs text-slate-500 font-bold uppercase mb-1">查询订单 ID</p>
          <p class="text-lg font-bold text-white">{{ selectedOrderId }}</p>
        </div>
        <button @click="syncSingle" :disabled="syncing"
          class="px-5 py-4 bg-slate-700 text-slate-300 text-sm font-bold rounded-xl hover:bg-slate-600 disabled:opacity-60 transition-all flex items-center gap-2">
          <span :class="['material-symbols-outlined text-sm', syncing ? 'animate-spin' : '']">sync</span>
          单票同步
        </button>
      </div>

      <div v-if="trackLoading" class="space-y-3">
        <div v-for="i in 4" :key="i" class="bg-slate-800 rounded-xl p-4 animate-pulse h-16"></div>
      </div>
      <div v-else-if="tracks.length === 0" class="text-center py-12 bg-slate-800/50 rounded-2xl">
        <span class="material-symbols-outlined text-3xl text-slate-600">location_off</span>
        <p class="text-slate-500 mt-2">暂无轨迹数据，尝试点击"单票同步"</p>
      </div>
      <div v-else class="space-y-3">
        <div v-for="(track, idx) in tracks" :key="track.id"
          :class="['bg-slate-800 rounded-xl p-4 flex gap-4 items-start', idx === 0 ? 'ring-1 ring-primary-container/30' : '']">
          <div :class="['w-2 h-2 rounded-full mt-2 flex-shrink-0', idx === 0 ? 'bg-primary-container' : 'bg-slate-600']"></div>
          <div class="flex-1">
            <p :class="['text-sm font-semibold', idx === 0 ? 'text-primary-container' : 'text-slate-300']">{{ track.trackContent }}</p>
            <div class="flex gap-4 mt-1">
              <p v-if="track.trackArea" class="text-xs text-slate-500 flex items-center gap-1">
                <span class="material-symbols-outlined text-xs">place</span>{{ track.trackArea }}
              </p>
              <p class="text-xs text-slate-500">{{ formatDate(track.trackTime) }}</p>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- Tips when no search -->
    <div v-else class="text-center py-20 bg-slate-800/20 rounded-2xl border border-dashed border-slate-700">
      <span class="material-symbols-outlined text-4xl text-slate-600 mb-3 block">location_searching</span>
      <p class="text-slate-400 font-medium">输入订单 ID 查询轨迹</p>
      <p class="text-slate-600 text-sm mt-1">或点击"全量批量同步"更新所有待更新订单</p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { trackingApi } from '@/api/tracking'

const searchOrderId = ref('')
const selectedOrderId = ref<number | null>(null)
const tracks = ref<any[]>([])
const trackLoading = ref(false)
const syncing = ref(false)
const batchSyncing = ref(false)

async function queryOrder() {
  if (!searchOrderId.value) return
  selectedOrderId.value = Number(searchOrderId.value)
  trackLoading.value = true
  try {
    const res: any = await trackingApi.adminByOrder(selectedOrderId.value)
    tracks.value = Array.isArray(res.data) ? res.data : []
  } finally {
    trackLoading.value = false
  }
}

function clearSearch() {
  selectedOrderId.value = null
  searchOrderId.value = ''
  tracks.value = []
}

async function syncSingle() {
  if (!selectedOrderId.value) return
  syncing.value = true
  try {
    await trackingApi.adminSync(selectedOrderId.value)
    ElMessage.success('同步成功')
    await queryOrder()
  } finally {
    syncing.value = false
  }
}

async function handleBatchSync() {
  await ElMessageBox.confirm('确认触发全量批量同步？将对所有未完成订单拉取最新轨迹，请勿频繁操作。', '确认同步', { type: 'warning' })
  batchSyncing.value = true
  try {
    await trackingApi.batchSync()
    ElMessage.success('批量同步任务已提交')
  } finally {
    batchSyncing.value = false
  }
}

function formatDate(d: string) {
  return d ? new Date(d).toLocaleString('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }) : '—'
}
</script>
