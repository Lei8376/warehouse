<template>
  <div class="mx-auto max-w-5xl space-y-4 p-4 md:p-6">
    <header><h2 class="text-2xl font-bold">物流查询</h2><p class="text-sm text-outline">查看自己的已发货订单。</p></header>
    <div class="grid items-start gap-4 md:grid-cols-[minmax(0,1fr)_minmax(0,1.5fr)]">
      <section class="card space-y-3">
        <label class="block text-sm">搜索订单号或国际运单号
          <input v-model.trim="keyword" class="input-field mt-1 w-full" type="search" />
        </label>
        <p v-if="listLoading" role="status">加载订单中…</p>
        <p v-else-if="listFailed">暂时无法读取运单。 <button class="text-primary" @click="loadSummary">重试</button></p>
        <p v-else-if="!filtered.length">{{ keyword ? '没有匹配的运单' : '暂无已发货订单' }}</p>
        <button v-for="item in filtered" :key="item.orderId" type="button"
          :aria-pressed="selected?.orderId === item.orderId"
          :class="['block w-full rounded-lg px-3 py-2 text-left text-sm', selected?.orderId === item.orderId ? 'bg-primary/10' : 'bg-surface-container-low']"
          @click="selectOrder(item.orderId)">
          <span class="block break-all font-mono font-bold">{{ item.orderNo }}</span>
          <span class="block break-all text-outline">{{ item.internationalNo || '国际运单号待同步' }}</span>
        </button>
      </section>

      <section class="card space-y-3">
        <p v-if="detailLoading" role="status">加载物流轨迹中…</p>
        <p v-else-if="detailFailed" role="alert">暂时无法查看此订单的物流。 <button class="text-primary" @click="loadDetails">重试</button></p>
        <p v-else-if="!selected">从左侧选择一张已发货订单。</p>
        <template v-else>
          <div class="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h3 class="font-bold">{{ selected.orderNo }}</h3>
              <p class="break-all text-sm">国际运单号 {{ selected.internationalNo || '待同步' }}</p>
              <p v-if="selected.carrier" class="text-sm text-outline">{{ selected.carrier }}</p>
            </div>
            <button v-if="selected.shipperHawbCode" type="button" class="btn-secondary px-3 py-2 text-sm"
              :disabled="syncing" @click="refreshTracking">{{ syncing ? '刷新中…' : '刷新轨迹' }}</button>
          </div>
          <p v-if="selected.trackSyncedAt" class="text-xs text-outline">同步于 {{ date(selected.trackSyncedAt) }}</p>
          <p v-if="!selected.trackList?.length" class="rounded-lg bg-surface-container-low p-3 text-sm">暂无承运商轨迹。</p>
          <ol v-else class="space-y-2" aria-label="运输轨迹">
            <li v-for="(event, index) in selected.trackList" :key="index" class="rounded-lg bg-surface-container-low p-3 text-sm">
              <p class="font-medium">{{ event.trackContent || event.trackStatus }}</p>
              <p class="text-xs text-outline">{{ [date(event.trackTime), event.trackArea].filter(Boolean).join(' · ') }}</p>
            </li>
          </ol>
        </template>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { trackingApi } from '@/api/tracking'

interface Trajectory {
  orderId: number
  orderNo: string
  internationalNo?: string
  shipperHawbCode?: string
  carrier?: string
  trackSyncedAt?: string
  trackList?: { trackTime?: string; trackArea?: string; trackContent?: string; trackStatus?: string }[]
}

const route = useRoute()
const router = useRouter()
const orders = ref<Trajectory[]>([])
const selected = ref<Trajectory>()
const keyword = ref('')
const listLoading = ref(false)
const listFailed = ref(false)
const detailLoading = ref(false)
const detailFailed = ref(false)
const syncing = ref(false)
let detailRequest = 0
const filtered = computed(() => {
  const term = keyword.value.toLowerCase()
  return orders.value.filter(order => order.orderNo?.toLowerCase().includes(term) || order.internationalNo?.toLowerCase().includes(term))
})

async function loadSummary() {
  listLoading.value = true
  listFailed.value = false
  try {
    const response = await trackingApi.mySummary()
    orders.value = Array.isArray(response.data) ? response.data : []
  } catch {
    listFailed.value = true
  } finally {
    listLoading.value = false
  }
}

function selectOrder(id: number) {
  if (String(route.query.orderId) === String(id)) loadDetails()
  else router.replace({ path: route.path, query: { orderId: id } })
}

async function loadDetails() {
  const request = ++detailRequest
  const orderId = Number(route.query.orderId)
  selected.value = undefined
  detailFailed.value = false
  detailLoading.value = false
  if (!Number.isSafeInteger(orderId) || orderId <= 0) return
  detailLoading.value = true
  try {
    const response = await trackingApi.byOrder(orderId)
    if (request === detailRequest) selected.value = response.data
  } catch {
    if (request === detailRequest) detailFailed.value = true
  } finally {
    if (request === detailRequest) detailLoading.value = false
  }
}

async function refreshTracking() {
  const order = selected.value
  if (!order?.shipperHawbCode || syncing.value) return
  syncing.value = true
  try {
    const response = await trackingApi.syncByOrder(order.orderId)
    if (selected.value?.orderId === order.orderId) selected.value = response.data
  } finally {
    syncing.value = false
  }
}

function date(value?: string) {
  return value ? new Date(value).toLocaleString('zh-CN') : ''
}

watch(() => route.query.orderId, loadDetails, { immediate: true })
onMounted(loadSummary)
</script>
