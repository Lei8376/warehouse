<template>
  <div class="p-10 max-w-6xl mx-auto animate-[fadeIn_0.3s_ease]">
    <header class="page-header">
      <h2 class="page-title">我的用户</h2>
      <p class="page-subtitle">管理您名下绑定的所有用户</p>
    </header>

    <!-- Filter -->
    <div class="flex gap-3 mb-6">
      <div class="relative flex-1 min-w-48">
        <span class="material-symbols-outlined absolute left-4 top-1/2 -translate-y-1/2 text-outline text-lg">search</span>
        <input v-model="keyword" @input="debouncedLoad" type="text" placeholder="搜索用户名、手机号..."
          class="input-field pl-11 h-10 text-sm" />
      </div>
      <button @click="loadList" class="btn-primary h-10 px-5 flex items-center gap-1.5">
        <span class="material-symbols-outlined text-base">refresh</span>刷新
      </button>
    </div>

    <!-- Table -->
    <div class="bg-surface-container-lowest rounded-3xl shadow-card overflow-hidden">
      <table class="data-table">
        <thead>
          <tr><th>用户名</th><th>真实姓名</th><th>手机</th><th>状态</th><th>订单数</th><th>绑定时间</th></tr>
        </thead>
        <tbody>
          <tr v-if="loading">
            <td colspan="6" class="text-center py-16 text-outline">
              <span class="material-symbols-outlined animate-spin text-3xl block mx-auto mb-2">progress_activity</span>
            </td>
          </tr>
          <tr v-else-if="list.length === 0">
            <td colspan="6" class="text-center py-16 text-outline">
              <span class="material-symbols-outlined text-4xl block mx-auto mb-2 text-teal-300">group</span>
              暂无绑定用户
            </td>
          </tr>
          <tr v-for="u in list" :key="u.userId">
            <td>
              <div class="flex items-center gap-3">
                <div class="w-8 h-8 bg-teal-100 rounded-full flex items-center justify-center">
                  <span class="text-sm font-bold text-teal-700">{{ u.username?.[0]?.toUpperCase() }}</span>
                </div>
                <span class="font-bold text-sm text-on-surface">{{ u.username }}</span>
              </div>
            </td>
            <td class="text-sm text-on-surface-variant">{{ u.realName || '—' }}</td>
            <td class="text-sm font-mono text-on-surface-variant">{{ u.phone || '—' }}</td>
            <td>
              <span :class="['badge', u.status === 1 ? 'badge-success' : 'badge-grey']">
                {{ u.status === 1 ? '正常' : '禁用' }}
              </span>
            </td>
            <td class="font-bold text-on-surface">{{ u.orderCount ?? 0 }}</td>
            <td class="text-xs text-outline">{{ formatDate(u.bindTime) }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { agentApi } from '@/api/agent'

const loading = ref(false)
const list = ref<any[]>([])
const keyword = ref('')

async function loadList() {
  loading.value = true
  try {
    const res = await agentApi.getCustomers({})
    list.value = res.data || []
  } finally {
    loading.value = false
  }
}

let timer: any
function debouncedLoad() { clearTimeout(timer); timer = setTimeout(loadList, 400) }

function formatDate(d: string) {
  if (!d) return '—'
  return new Date(d).toLocaleDateString('zh-CN', { month: 'short', day: 'numeric' })
}

onMounted(loadList)
</script>
