<template>
  <div class="mx-auto max-w-5xl space-y-4 p-4 md:p-6">
    <header>
      <h2 class="text-2xl font-bold">我的集运</h2>
      <p class="mt-1 text-sm text-on-surface-variant">包裹寄到仓库后，选中要一起发出的包裹并确认收件地址。</p>
    </header>
    <div class="grid gap-3 sm:grid-cols-2">
      <RouterLink v-for="item in entries" :key="item.to" :to="item.to"
        class="rounded-xl bg-surface-container-lowest p-4 shadow-card hover:bg-surface-container-low">
        <h3 class="font-semibold text-primary">{{ item.label }}</h3>
        <p class="mt-1 text-sm text-on-surface-variant">{{ item.description }}</p>
      </RouterLink>
    </div>
  </div>
</template>

<script setup lang="ts">
const entries = [
  { to: '/user/forecast', label: '包裹预报', description: '填写寄往仓库的国内快递单号。' },
  { to: '/user/parcels?status=20', label: '申请集运', description: '查看入库重量和照片，选择要合运的包裹。' },
  { to: '/user/orders', label: '我的集运订单', description: '查看合包、报价、收款和发货进度。' },
  { to: '/user/tracking', label: '物流查询', description: '查询已发货订单的国际运单和物流轨迹。' },
  { to: '/user/address', label: '地址簿', description: '管理常用收件地址。' },
  { to: '/user/abnormal', label: '异常件', description: '查看仓库发来的包裹问题。' },
]
</script>
