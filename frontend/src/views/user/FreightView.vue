<template>
  <div class="p-10 max-w-4xl mx-auto animate-[fadeIn_0.3s_ease]">
    <header class="page-header">
      <h2 class="page-title">运费试算</h2>
      <p class="page-subtitle">输入包裹信息，实时获取运费估算</p>
    </header>

    <div class="grid grid-cols-1 lg:grid-cols-2 gap-8">
      <!-- Input -->
      <div class="card space-y-5">
        <div class="section-label"><h3 class="section-title">包裹参数</h3></div>
        <div class="space-y-1.5">
          <label class="text-xs font-bold text-on-surface-variant">目的国</label>
          <select v-model="form.destCountry" class="input-field">
            <option value="">请选择目的国</option>
            <option value="AU">澳大利亚</option><option value="GB">英国</option>
            <option value="US">美国</option><option value="CA">加拿大</option>
            <option value="NZ">新西兰</option><option value="DE">德国</option>
          </select>
        </div>
        <div class="grid grid-cols-2 gap-4">
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">实重 (kg)</label>
            <input v-model.number="form.weight" type="number" step="0.01" min="0.1" placeholder="0.00" class="input-field" />
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">渠道</label>
            <select v-model="form.channelId" class="input-field">
              <option value="">全部渠道</option>
              <option v-for="c in channels" :key="c.id" :value="c.id">{{ c.name }}</option>
            </select>
          </div>
        </div>
        <div class="section-label mt-2"><h3 class="section-title">体积尺寸 (cm)</h3></div>
        <div class="grid grid-cols-3 gap-4">
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">长</label>
            <input v-model.number="form.length" type="number" min="1" placeholder="0" class="input-field" />
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">宽</label>
            <input v-model.number="form.width" type="number" min="1" placeholder="0" class="input-field" />
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">高</label>
            <input v-model.number="form.height" type="number" min="1" placeholder="0" class="input-field" />
          </div>
        </div>
        <button @click="calculate" :disabled="loading" class="btn-primary w-full flex items-center justify-center gap-2">
          <span class="material-symbols-outlined text-base">calculate</span>
          {{ loading ? '计算中...' : '立即试算' }}
        </button>
      </div>

      <!-- Result -->
      <div class="space-y-4">
        <div v-if="!results.length" class="card h-full flex flex-col items-center justify-center text-center py-16">
          <div class="w-16 h-16 bg-surface-container rounded-full flex items-center justify-center mb-4">
            <span class="material-symbols-outlined text-3xl text-outline">calculate</span>
          </div>
          <p class="font-bold text-on-surface">填写参数后点击试算</p>
          <p class="text-sm text-outline mt-1">我们将为您匹配最优方案</p>
        </div>

        <div v-for="r in results" :key="r.channelId"
          :class="['rounded-3xl p-6 border transition-all cursor-pointer',
            selected === r.channelId ? 'border-primary bg-primary/5 shadow-primary-sm' : 'border-outline-variant/20 bg-surface-container-lowest hover:border-primary/30']"
          @click="selected = r.channelId">
          <div class="flex items-start justify-between mb-4">
            <div>
              <p class="font-bold text-on-surface">{{ r.channelName }}</p>
              <p class="text-xs text-outline mt-0.5">预计 {{ r.estimatedDays }} 个工作日</p>
            </div>
            <div class="text-right">
              <p class="text-2xl font-black text-primary">¥{{ r.totalFee }}</p>
              <p class="text-[10px] text-outline">计费重 {{ r.billingWeight }} kg</p>
            </div>
          </div>
          <div class="grid grid-cols-3 gap-2 text-xs">
            <div class="bg-surface-container-low p-2 rounded-xl text-center">
              <p class="text-outline mb-0.5">基础运费</p>
              <p class="font-bold text-on-surface">¥{{ r.baseFee }}</p>
            </div>
            <div class="bg-surface-container-low p-2 rounded-xl text-center">
              <p class="text-outline mb-0.5">燃油附加</p>
              <p class="font-bold text-on-surface">¥{{ r.fuelFee }}</p>
            </div>
            <div class="bg-surface-container-low p-2 rounded-xl text-center">
              <p class="text-outline mb-0.5">操作费</p>
              <p class="font-bold text-on-surface">¥{{ r.handlingFee }}</p>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { freightApi } from '@/api/freight'
import { channelApi } from '@/api/channel'

const loading = ref(false)
const selected = ref<number | null>(null)
const results = ref<any[]>([])
const channels = ref<any[]>([])
const form = ref({ destCountry: '', weight: 1, length: 0, width: 0, height: 0, channelId: '' })

onMounted(async () => {
  try {
    const r = await channelApi.list()
    channels.value = r.data || []
  } catch {}
})

async function calculate() {
  if (!form.value.destCountry || !form.value.weight) {
    ElMessage.warning('请填写目的国和重量')
    return
  }
  loading.value = true
  results.value = []
  try {
    const res = await freightApi.trial(form.value)
    results.value = Array.isArray(res.data) ? res.data : [res.data]
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '试算失败')
  } finally {
    loading.value = false
  }
}
</script>
