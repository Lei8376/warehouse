<template>
  <div class="w-full max-w-3xl p-4 md:p-6">
    <h2 class="text-2xl font-bold mb-4">消息</h2>

    <div v-if="binding?.enabled" class="mb-4 rounded-xl bg-surface-container-low p-4 flex flex-wrap items-center gap-2">
      <p class="flex-1">{{ binding.bound ? '已绑定微信报价提醒' : '绑定微信，接收集运报价提醒' }}</p>
      <button v-if="inWechat" type="button" class="btn-secondary px-3 py-2" :disabled="bindingBusy" @click="beginBinding">
        {{ binding.bound ? '更换绑定' : '绑定微信' }}
      </button>
      <p v-else-if="!binding.bound" class="text-sm text-outline">请在微信内打开此页面绑定，并关注服务号。</p>
    </div>

    <p v-if="busy && !notices.length" role="status">正在加载消息…</p>
    <p v-else-if="failed && !notices.length" role="alert">暂时无法加载消息。</p>
    <p v-else-if="!notices.length">暂无报价消息。</p>
    <article v-for="notice in notices" :key="notice.id" class="rounded-xl bg-surface-container-lowest p-4 mb-3 shadow-card">
      <div class="flex flex-wrap justify-between gap-2">
        <strong>{{ notice.read ? '集运报价已出' : '新报价 · 集运报价已出' }}</strong>
        <time :datetime="notice.createdAt" class="text-sm text-outline">{{ notice.createdAt.replace('T', ' ') }}</time>
      </div>
      <p class="mt-1">订单 {{ notice.orderNo }} · 报价 ¥{{ Number(notice.amount).toFixed(2) }}</p>
      <button type="button" class="mt-2 text-primary font-bold" @click="openOrder(notice)">
        {{ notice.awaitingPayment ? '查看订单与付款' : '查看订单' }}
      </button>
    </article>
    <button v-if="more || failed" type="button" class="btn-secondary px-3 py-2" :disabled="busy" @click="load">
      {{ failed ? '重试' : '加载更早的消息' }}
    </button>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { notificationsApi } from '@/api/notifications'

interface Notice {
  id: number
  orderId: number
  orderNo: string
  amount: number
  createdAt: string
  read: boolean
  awaitingPayment: boolean
}

const route = useRoute()
const router = useRouter()
const notices = ref<Notice[]>([])
const binding = ref<{ enabled: boolean; bound: boolean }>()
const busy = ref(false)
const bindingBusy = ref(false)
const failed = ref(false)
const more = ref(false)
const inWechat = /MicroMessenger/i.test(navigator.userAgent)

async function load() {
  if (busy.value) return
  busy.value = true
  failed.value = false
  try {
    const { data } = await notificationsApi.inbox(notices.value.at(-1)?.id)
    notices.value.push(...data.notices)
    more.value = data.more
  } catch {
    failed.value = true
  } finally {
    busy.value = false
  }
}

async function openOrder(notice: Notice) {
  if (!notice.read) {
    try {
      await notificationsApi.markRead(notice.id)
      window.dispatchEvent(new Event('quote-notices-changed'))
    } catch {
      // The order remains accessible if marking a notice as read fails.
    }
  }
  await router.push({ path: '/user/orders', query: { orderId: notice.orderId } })
}

async function beginBinding() {
  if (bindingBusy.value) return
  bindingBusy.value = true
  try {
    const { data } = await notificationsApi.beginBinding()
    window.location.assign(data)
  } finally {
    bindingBusy.value = false
  }
}

onMounted(async () => {
  void load()
  const { code, state } = route.query
  if (typeof code === 'string' && typeof state === 'string') {
    await router.replace({ path: route.path, query: {}, hash: '' })
    try {
      await notificationsApi.finishBinding(code, state)
    } catch {
      // The request layer displays the authorization error.
    }
  }
  binding.value = (await notificationsApi.binding()).data
})
</script>
