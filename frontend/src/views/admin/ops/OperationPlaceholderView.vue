<template>
  <div class="p-10 max-w-7xl mx-auto animate-[fadeIn_0.3s_ease]">
    <header class="page-header flex items-start justify-between gap-4">
      <div>
        <h2 class="page-title">{{ config.title }}</h2>
        <p class="page-subtitle">{{ config.description }}</p>
      </div>
      <div class="flex flex-wrap gap-2">
        <button
          v-for="action in config.actions"
          :key="action.label"
          @click="handleAction(action)"
          :class="action.primary === false ? 'btn-secondary' : 'btn-primary'"
          class="flex items-center gap-2"
        >
          <span v-if="action.icon" class="material-symbols-outlined text-base">{{ action.icon }}</span>
          {{ action.label }}
        </button>
      </div>
    </header>

    <div class="grid grid-cols-1 xl:grid-cols-12 gap-6">
      <section class="xl:col-span-8 space-y-6">
        <div class="bg-surface-container-lowest rounded-3xl p-6 shadow-card">
          <div class="grid grid-cols-1 md:grid-cols-3 gap-4">
            <div
              v-for="stat in config.stats"
              :key="stat.label"
              class="bg-surface-container-low rounded-2xl p-4"
            >
              <p class="text-[10px] uppercase tracking-widest text-outline font-bold">{{ stat.label }}</p>
              <p class="text-2xl font-black text-primary mt-2">{{ stat.value }}</p>
              <p class="text-xs text-outline mt-1">{{ stat.hint }}</p>
            </div>
          </div>
        </div>

        <div class="bg-surface-container-lowest rounded-3xl p-6 shadow-card space-y-4">
          <div class="flex items-center justify-between">
            <div>
              <h3 class="text-lg font-bold text-on-surface">一期页面骨架</h3>
              <p class="text-sm text-outline">入口、筛选和列表结构已预留，后续可继续对接真实接口与业务规则。</p>
            </div>
            <span class="badge badge-pending">待深度联调</span>
          </div>

          <div class="overflow-x-auto">
            <table class="data-table min-w-[720px]">
              <thead>
                <tr>
                  <th v-for="column in config.columns" :key="column">{{ column }}</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="(row, rowIndex) in previewRows" :key="rowIndex">
                  <td v-for="column in config.columns" :key="column" class="text-sm text-on-surface-variant">
                    {{ row[column] || '—' }}
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </section>

      <aside class="xl:col-span-4 space-y-4">
        <div class="card space-y-3">
          <h3 class="section-title">业务要点</h3>
          <div class="space-y-2">
            <div
              v-for="item in config.bullets"
              :key="item"
              class="flex items-start gap-2 text-sm text-on-surface-variant"
            >
              <span class="material-symbols-outlined text-primary text-base mt-0.5">task_alt</span>
              <span>{{ item }}</span>
            </div>
          </div>
        </div>

        <div class="card space-y-3">
          <h3 class="section-title">待后端补充</h3>
          <div class="space-y-2 text-sm text-on-surface-variant">
            <div
              v-for="item in config.backendNeeds"
              :key="item"
              class="flex items-start gap-2"
            >
              <span class="material-symbols-outlined text-outline text-base mt-0.5">hub</span>
              <span>{{ item }}</span>
            </div>
          </div>
        </div>
      </aside>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'

interface PlaceholderAction {
  label: string
  icon?: string
  to?: string
  message?: string
  primary?: boolean
}

interface PlaceholderStat {
  label: string
  value: string
  hint: string
}

interface PlaceholderConfig {
  title: string
  description: string
  columns: string[]
  bullets: string[]
  backendNeeds: string[]
  actions: PlaceholderAction[]
  stats: PlaceholderStat[]
}

const route = useRoute()
const router = useRouter()

const defaultConfig: PlaceholderConfig = {
  title: '模块建设中',
  description: '该页面已完成一期入口预留，可继续对接真实接口与规则。',
  columns: ['编号', '说明', '状态'],
  bullets: ['保留筛选区、列表区和操作入口。'],
  backendNeeds: ['补充该模块的查询、保存和操作日志接口。'],
  actions: [],
  stats: [
    { label: '入口状态', value: 'Ready', hint: '菜单与路由已接入' },
    { label: '接口状态', value: 'Planned', hint: '等待后端联调' },
    { label: '下一步', value: 'Connect', hint: '补真实数据与规则' },
  ],
}

const config = computed(() => {
  const metaConfig = route.meta.placeholderConfig as PlaceholderConfig | undefined
  return metaConfig || defaultConfig
})

const previewRows = computed(() =>
  Array.from({ length: 3 }).map((_, index) => {
    const row: Record<string, string> = {}
    config.value.columns.forEach((column, columnIndex) => {
      row[column] =
        columnIndex === 0
          ? `${String(route.name || 'ROW')}-${index + 1}`
          : columnIndex === config.value.columns.length - 1
            ? '待完善'
            : `${config.value.title}预留字段`
    })
    return row
  }),
)

function handleAction(action: PlaceholderAction) {
  if (action.to) {
    router.push(action.to)
    return
  }
  ElMessage.info(action.message || '该能力将在后续联调中接入')
}
</script>
