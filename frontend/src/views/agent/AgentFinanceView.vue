<template>
  <div class="p-10 max-w-5xl mx-auto animate-[fadeIn_0.3s_ease]">
    <header class="page-header">
      <h2 class="page-title">财务概览</h2>
      <p class="page-subtitle">查看您的结算收益与账单明细</p>
    </header>

    <div class="grid grid-cols-2 md:grid-cols-3 gap-4 mb-8">
      <div v-for="s in summary" :key="s.label" class="stat-card">
        <div class="flex items-center justify-between mb-3">
          <span class="text-xs font-bold text-outline uppercase tracking-wide">{{ s.label }}</span>
          <span class="material-symbols-outlined text-teal-500 text-xl">{{ s.icon }}</span>
        </div>
        <p class="text-2xl font-black text-on-surface">{{ s.value }}</p>
      </div>
    </div>

    <div class="card">
      <div class="flex flex-col items-center justify-center py-16 text-center">
        <div class="w-20 h-20 bg-teal-50 rounded-full flex items-center justify-center mx-auto mb-4">
          <span class="material-symbols-outlined text-4xl text-teal-400">account_balance</span>
        </div>
        <p class="font-bold text-on-surface">详细账单报表</p>
        <p class="text-sm text-on-surface-variant mt-1 max-w-sm">完整的财务报表功能（月度结算单、提现记录等）正在开发中，请联系管理员查询详细数据。</p>
        <div class="mt-6 px-5 py-3 bg-surface-container-low rounded-xl text-xs text-outline">
          功能开发中 · 预计下个版本上线
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'

const summary = ref([
  { label: '本月收益', icon: 'trending_up', value: '¥ —' },
  { label: '上月结算', icon: 'payments', value: '¥ —' },
  { label: '累计收益', icon: 'account_balance_wallet', value: '¥ —' },
])
</script>
