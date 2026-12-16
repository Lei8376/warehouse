<template>
  <div class="max-w-5xl mx-auto">
    <header class="mb-8">
      <h2 class="text-3xl font-bold tracking-tight text-on-surface mb-1">运费试算</h2>
      <p class="text-on-surface-variant">预报前比较多渠道报价，选择最优方案</p>
    </header>

    <div class="flex gap-8">
      <!-- Query Form -->
      <div class="w-80 flex-shrink-0">
        <div class="bg-surface-container-lowest rounded-xl p-6 shadow-[0_8px_32px_-8px_rgba(0,0,0,0.04)] sticky top-24">
          <h3 class="text-sm font-bold text-on-surface mb-5 flex items-center gap-2">
            <span class="material-symbols-outlined text-primary text-lg">tune</span> 查询条件
          </h3>

          <div class="space-y-4">
            <div>
              <label class="block text-xs font-bold text-on-surface-variant uppercase tracking-wider mb-2">目的国家代码 *</label>
              <input v-model="form.countryCode" type="text" placeholder="如 GB / US" maxlength="2"
                class="w-full px-3 py-3 bg-surface-container-low border-0 rounded-xl focus:ring-2 focus:ring-primary/20 outline-none text-on-surface text-sm placeholder:text-outline/60 uppercase font-mono" />
            </div>
            <div class="grid grid-cols-2 gap-2">
              <div>
                <label class="block text-xs font-bold text-on-surface-variant uppercase tracking-wider mb-2">省/州</label>
                <input v-model="form.province" type="text" placeholder="可选"
                  class="w-full px-3 py-3 bg-surface-container-low border-0 rounded-xl focus:ring-2 focus:ring-primary/20 outline-none text-on-surface text-sm placeholder:text-outline/60" />
              </div>
              <div>
                <label class="block text-xs font-bold text-on-surface-variant uppercase tracking-wider mb-2">邮编</label>
                <input v-model="form.postCode" type="text" placeholder="可选"
                  class="w-full px-3 py-3 bg-surface-container-low border-0 rounded-xl focus:ring-2 focus:ring-primary/20 outline-none text-on-surface text-sm placeholder:text-outline/60" />
              </div>
            </div>
            <div>
              <label class="block text-xs font-bold text-on-surface-variant uppercase tracking-wider mb-2">重量 (KG) *</label>
              <input v-model.number="form.weightKg" type="number" min="0.01" step="0.1" placeholder="0.1"
                class="w-full px-3 py-3 bg-surface-container-low border-0 rounded-xl focus:ring-2 focus:ring-primary/20 outline-none text-on-surface text-sm" />
            </div>
            <div>
              <label class="block text-xs font-bold text-on-surface-variant uppercase tracking-wider mb-2">尺寸 (CM) 长 × 宽 × 高</label>
              <div class="grid grid-cols-3 gap-1.5">
                <input v-model.number="form.lengthCm" type="number" min="0" placeholder="长"
                  class="w-full px-2 py-2.5 bg-surface-container-low border-0 rounded-lg focus:ring-2 focus:ring-primary/20 outline-none text-on-surface text-xs text-center" />
                <input v-model.number="form.widthCm" type="number" min="0" placeholder="宽"
                  class="w-full px-2 py-2.5 bg-surface-container-low border-0 rounded-lg focus:ring-2 focus:ring-primary/20 outline-none text-on-surface text-xs text-center" />
                <input v-model.number="form.heightCm" type="number" min="0" placeholder="高"
                  class="w-full px-2 py-2.5 bg-surface-container-low border-0 rounded-lg focus:ring-2 focus:ring-primary/20 outline-none text-on-surface text-xs text-center" />
              </div>
            </div>

            <!-- Safety flags -->
            <div>
              <label class="block text-xs font-bold text-on-surface-variant uppercase tracking-wider mb-3">特殊属性</label>
              <div class="grid grid-cols-2 gap-2">
                <label v-for="flag in safetyFlags" :key="flag.key" @click="(form as any)[flag.key] = !(form as any)[flag.key]"
                  :class="['flex items-center gap-2 px-3 py-2 rounded-lg cursor-pointer transition-all text-xs font-medium',
                    (form as any)[flag.key] ? 'bg-primary/10 text-primary' : 'bg-surface-container-low text-on-surface-variant hover:bg-surface-container']">
                  <span class="material-symbols-outlined text-sm" style="font-variation-settings:'FILL' 1">
                    {{ (form as any)[flag.key] ? 'check_box' : 'check_box_outline_blank' }}
                  </span>
                  {{ flag.label }}
                </label>
              </div>
            </div>

            <button @click="handleTrial" :disabled="loading"
              class="w-full py-3.5 bg-primary text-white font-bold rounded-xl shadow-lg shadow-primary/20 hover:bg-primary-container active:scale-95 transition-all disabled:opacity-60 text-sm flex items-center justify-center gap-2">
              <span v-if="loading" class="material-symbols-outlined animate-spin text-sm">progress_activity</span>
              <span class="material-symbols-outlined text-sm" v-else>calculate</span>
              {{ loading ? '计算中...' : '立即试算' }}
            </button>
          </div>
        </div>
      </div>

      <!-- Results -->
      <div class="flex-1">
        <!-- Empty state -->
        <div v-if="!results.length && !loading" class="flex flex-col items-center justify-center py-20 text-center">
          <div class="w-20 h-20 bg-primary-fixed/30 rounded-full flex items-center justify-center mb-4">
            <span class="material-symbols-outlined text-3xl text-primary">calculate</span>
          </div>
          <h3 class="text-lg font-bold text-on-surface mb-2">填写查询条件</h3>
          <p class="text-on-surface-variant text-sm max-w-xs">输入目的国家和重量，即可获取所有可用渠道的实时报价</p>
        </div>

        <!-- Loading -->
        <div v-if="loading" class="space-y-4">
          <div v-for="i in 4" :key="i" class="bg-surface-container-lowest rounded-xl p-5 animate-pulse">
            <div class="flex justify-between mb-3">
              <div class="h-5 bg-surface-container-high rounded w-1/3"></div>
              <div class="h-5 bg-surface-container-high rounded w-1/4"></div>
            </div>
            <div class="h-3 bg-surface-container-high rounded w-1/2"></div>
          </div>
        </div>

        <!-- Quote Cards -->
        <div v-if="results.length" class="space-y-4">
          <div class="flex items-center justify-between mb-4">
            <p class="text-sm text-on-surface-variant font-medium">找到 <span class="text-on-surface font-bold">{{ results.length }}</span> 个可用渠道</p>
            <button @click="sortByPrice" class="flex items-center gap-1 text-xs font-bold text-primary hover:underline">
              <span class="material-symbols-outlined text-sm">sort</span>
              按价格排序
            </button>
          </div>

          <div
            v-for="(quote, idx) in results"
            :key="quote.productCode"
            :class="['bg-surface-container-lowest rounded-xl p-5 transition-all duration-200 hover:shadow-lg hover:shadow-slate-200/60 border',
              idx === 0 && priceSorted && comparableCurrencies ? 'border-primary/20 ring-1 ring-primary/10' : 'border-transparent hover:border-outline-variant/30']"
          >
            <div class="flex items-start justify-between mb-4">
              <div>
                <div class="flex items-center gap-2 mb-1">
                  <h4 class="font-bold text-on-surface">{{ quote.productName || quote.productCode }}</h4>
                  <span v-if="idx === 0 && priceSorted && comparableCurrencies" class="px-2 py-0.5 bg-primary/10 text-primary text-xs font-bold rounded-full">最优价格</span>
                </div>
                <p class="text-xs text-on-surface-variant">时效：{{ quote.aging || '未提供' }}</p>
              </div>
              <div class="text-right">
                <p class="text-2xl font-black text-primary">{{ quote.totalAmount ?? quote.freightAmount }} {{ quote.freightCurrencyCode || '' }}</p>
                <p class="text-xs text-on-surface-variant">计费重 {{ quote.chargeValue }}{{ quote.chargeUnit }}</p>
              </div>
            </div>

            <!-- Fee Breakdown -->
            <div v-if="quote.otherFees?.length" class="mb-4 p-3 bg-surface-container-low rounded-lg">
              <p class="text-xs font-bold text-on-surface-variant mb-2">费用明细</p>
              <div class="space-y-1">
                <div v-for="fee in quote.otherFees" :key="fee.feeKindName" class="flex justify-between text-xs">
                  <span class="text-on-surface-variant">{{ fee.feeKindName }}</span>
                  <span class="text-on-surface font-medium">{{ fee.amount }} {{ fee.currencyCode || quote.freightCurrencyCode || '' }}</span>
                </div>
              </div>
            </div>

            <div v-if="quote.formula" class="mb-4 text-xs text-on-surface-variant/70 font-mono bg-surface-container-low px-3 py-2 rounded-lg">
              计费公式：{{ quote.formula }}
            </div>

            <button
              @click="goForecast(quote)"
              class="w-full py-2.5 text-sm font-bold border border-primary/30 text-primary rounded-xl hover:bg-primary hover:text-white transition-all active:scale-[0.98]"
            >
              选择此渠道去预报
              <span class="material-symbols-outlined text-sm ml-1">arrow_forward</span>
            </button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { freightApi } from '@/api/freight'

const router = useRouter()
const loading = ref(false)
const results = ref<any[]>([])

const safetyFlags = [
  { key: 'hasBattery', label: '含电池' },
  { key: 'hasMagnet', label: '含磁铁' },
  { key: 'hasLiquid', label: '含液体' },
  { key: 'hasPowder', label: '含粉末' },
]

const form = ref({
  countryCode: '',
  province: '',
  postCode: '',
  weightKg: 0.5,
  lengthCm: 0,
  widthCm: 0,
  heightCm: 0,
  hasBattery: false,
  hasMagnet: false,
  hasLiquid: false,
  hasPowder: false,
})

async function handleTrial() {
  if (!form.value.countryCode || form.value.countryCode.length !== 2) {
    ElMessage.warning('请填写2位国家代码（如 GB）')
    return
  }
  if (!form.value.weightKg || form.value.weightKg <= 0) {
    ElMessage.warning('请填写有效重量')
    return
  }
  loading.value = true
  results.value = []
  priceSorted.value = false
  try {
    const res: any = await freightApi.trial(form.value)
    results.value = Array.isArray(res.data) ? res.data : [res.data]
  } catch {
    //
  } finally {
    loading.value = false
  }
}

const priceSorted = ref(false)
const comparableCurrencies = computed(() => results.value.length > 0 && !!results.value[0]?.freightCurrencyCode
  && results.value.every(quote => quote.freightCurrencyCode === results.value[0]?.freightCurrencyCode))

function sortByPrice() {
  if (!comparableCurrencies.value) {
    ElMessage.warning('币种不同或缺失，无法直接比较价格')
    return
  }
  priceSorted.value = true
  results.value.sort((a, b) => (a.totalAmount ?? a.freightAmount ?? 0) - (b.totalAmount ?? b.freightAmount ?? 0))
}

function goForecast(quote: any) {
  router.push({ path: '/user/parcels', query: { productCode: quote.productCode } })
}
</script>
