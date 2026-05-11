<template>
  <div class="p-10 max-w-5xl mx-auto animate-[fadeIn_0.3s_ease]">
    <header class="page-header">
      <h2 class="page-title">渠道定价</h2>
      <p class="page-subtitle">为您的用户配置专属物流定价方案</p>
    </header>

    <div v-if="loading" class="text-center py-20 text-outline">
      <span class="material-symbols-outlined animate-spin text-4xl block mb-3">progress_activity</span>加载中...
    </div>

    <div v-else class="space-y-4">
      <div v-for="ch in channels" :key="ch.id" class="card hover:shadow-primary-sm transition-all">
        <div class="flex flex-col md:flex-row md:items-center justify-between gap-4">
          <!-- Channel Info -->
          <div class="flex items-center gap-4">
            <div class="w-12 h-12 bg-teal-50 rounded-xl flex items-center justify-center">
              <span class="material-symbols-outlined text-teal-600 icon-filled">hub</span>
            </div>
            <div>
              <p class="font-bold text-on-surface">{{ ch.channelName }}</p>
              <p class="text-xs text-outline mt-0.5">{{ ch.countryCode || '全球' }} · 基础价 ¥{{ ch.basePrice }}/kg</p>
            </div>
          </div>

          <!-- Price Rule -->
          <div class="flex items-center gap-3 flex-wrap">
            <div class="flex items-center gap-2 bg-surface-container-low rounded-xl p-3">
              <select v-model="ch._markupType" class="text-sm font-bold bg-transparent outline-none text-on-surface">
                <option value="FIXED">固定加价</option>
                <option value="PERCENT">百分比加价</option>
              </select>
            </div>
            <div class="relative">
              <input v-model.number="ch._markupValue" type="number" step="0.01" min="0"
                class="input-field w-32 text-right pr-8 font-bold" />
              <span class="absolute right-3 top-1/2 -translate-y-1/2 text-outline text-sm font-bold">
                {{ ch._markupType === 'FIXED' ? '¥' : '%' }}
              </span>
            </div>
            <button @click="saveRule(ch)"
              class="px-5 py-2.5 bg-teal-500 text-white text-sm font-bold rounded-xl hover:bg-teal-600 transition-colors shadow-sm">
              保存
            </button>
          </div>
        </div>

        <!-- Preview -->
        <div v-if="ch._markupValue > 0" class="mt-4 pt-4 border-t border-surface-container-high">
          <div class="flex items-center gap-2 text-xs text-on-surface-variant">
            <span class="material-symbols-outlined text-sm text-teal-500">arrow_forward</span>
            用户将看到的价格：
            <span class="font-black text-teal-600 text-sm ml-1">
              ¥{{ computedPrice(ch) }}/kg
            </span>
            <span class="text-outline">（基础价 ¥{{ ch.basePrice }} + 加价 {{ ch._markupType === 'PERCENT' ? ch._markupValue + '%' : '¥' + ch._markupValue }}）</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { agentApi } from '@/api/agent'

const loading = ref(false)
const channels = ref<any[]>([])

onMounted(async () => {
  loading.value = true
  try {
    const [chRes, rulesRes] = await Promise.all([agentApi.getChannels(), agentApi.getPriceRules()])
    const rules: Record<number, any> = {}
    for (const r of (rulesRes.data || [])) rules[r.channelId] = r
    channels.value = (chRes.data || []).map((ch: any) => ({
      ...ch,
      _markupType: rules[ch.id]?.markupType || 'FIXED',
      _markupValue: rules[ch.id]?.markupValue || 0,
    }))
  } finally {
    loading.value = false
  }
})

function computedPrice(ch: any) {
  const base = Number(ch.basePrice) || 0
  const v = Number(ch._markupValue) || 0
  if (ch._markupType === 'PERCENT') return (base * (1 + v / 100)).toFixed(2)
  return (base + v).toFixed(2)
}

async function saveRule(ch: any) {
  try {
    await agentApi.setPriceRule({ channelId: ch.id, markupType: ch._markupType, markupValue: ch._markupValue })
    ElMessage.success('定价已保存')
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '保存失败')
  }
}
</script>
