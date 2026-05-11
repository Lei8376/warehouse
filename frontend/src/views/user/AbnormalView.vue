<template>
  <div class="p-10 max-w-5xl mx-auto animate-[fadeIn_0.3s_ease]">
    <header class="page-header">
      <h2 class="page-title">异常件</h2>
      <p class="page-subtitle">查看您的异常包裹及处理进度</p>
    </header>

    <div v-if="loading" class="text-center py-16 text-outline">
      <span class="material-symbols-outlined animate-spin text-3xl block mb-3">progress_activity</span>
    </div>

    <div v-else-if="list.length === 0" class="text-center py-20">
      <div class="w-20 h-20 bg-green-50 rounded-full flex items-center justify-center mx-auto mb-4">
        <span class="material-symbols-outlined text-4xl text-green-500">check_circle</span>
      </div>
      <p class="font-bold text-on-surface">暂无异常件</p>
      <p class="text-sm text-outline mt-1">您的所有包裹状态正常</p>
    </div>

    <div v-else class="space-y-4">
      <div v-for="item in list" :key="item.id" class="card border-l-4 border-error">
        <div class="flex flex-col md:flex-row md:items-center justify-between gap-4">
          <div class="flex items-start gap-4">
            <div class="w-10 h-10 bg-error-container rounded-xl flex items-center justify-center">
              <span class="material-symbols-outlined text-on-error-container text-xl icon-filled">report_problem</span>
            </div>
            <div>
              <p class="font-black text-on-surface">{{ item.trackingNo }}</p>
              <p class="text-sm text-error font-bold mt-0.5">{{ item.abnormalReason }}</p>
              <p class="text-xs text-outline mt-1">{{ formatDate(item.createdAt) }}</p>
            </div>
          </div>
          <span :class="['badge', abnormalStatusClass(item.abnormalStatus)]">
            {{ abnormalStatusLabel(item.abnormalStatus) }}
          </span>
        </div>
        <div v-if="item.remark" class="mt-4 pt-4 border-t border-surface-container-high">
          <p class="text-sm text-on-surface-variant">
            <span class="font-bold text-on-surface">仓库备注：</span>{{ item.remark }}
          </p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import request from '@/api/request'

const loading = ref(false)
const list = ref<any[]>([])

onMounted(async () => {
  loading.value = true
  try {
    const res = await request.get('/abnormal/my')
    list.value = res.data?.list || res.data || []
  } finally { loading.value = false }
})

function abnormalStatusLabel(s: string) {
  const m: Record<string, string> = { PENDING: '待处理', PROCESSING: '处理中', RESOLVED: '已处理', RETURNED: '已退件' }
  return m[s] || s
}
function abnormalStatusClass(s: string) {
  const m: Record<string, string> = { PENDING: 'badge-error', PROCESSING: 'badge-pending', RESOLVED: 'badge-success', RETURNED: 'badge-grey' }
  return m[s] || 'badge-grey'
}
function formatDate(d: string) {
  if (!d) return '—'
  return new Date(d).toLocaleDateString('zh-CN', { month: 'short', day: 'numeric' })
}
</script>
