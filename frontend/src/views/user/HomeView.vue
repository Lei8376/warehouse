<template>
  <div class="w-full p-4 md:p-6 space-y-4">
    <section class="rounded-2xl p-6 text-white bg-gradient-to-r from-primary to-tertiary">
      <p class="text-sm opacity-90">高效快捷</p>
      <h2 class="text-2xl font-black mt-1">服务到家</h2>
      <p class="text-sm mt-2 opacity-90">让您放心的集运</p>
    </section>

    <section class="bg-surface-container-lowest rounded-2xl p-4 shadow-card">
      <p class="text-sm font-bold mb-3">主功能</p>
      <div class="grid grid-cols-1 md:grid-cols-2 gap-3">
        <button class="p-4 rounded-xl bg-surface-container text-left hover:bg-surface-container-high" @click="router.push('/user/forecast')">
          <p class="font-bold">包裹预报</p>
          <p class="text-xs text-outline mt-1">即将到达国内仓库的包裹</p>
        </button>
        <button class="p-4 rounded-xl bg-surface-container text-left hover:bg-surface-container-high" @click="router.push('/user/parcels?status=20')">
          <p class="font-bold">申请打包</p>
          <p class="text-xs text-outline mt-1">选择已入库包裹发起集运申请</p>
        </button>
      </div>
    </section>

    <section class="bg-surface-container-lowest rounded-2xl p-4 shadow-card">
      <p class="text-sm font-bold mb-3">状态快捷入口</p>
      <div class="grid grid-cols-2 md:grid-cols-4 gap-3">
        <button class="p-3 rounded-xl bg-surface-container hover:bg-surface-container-high text-sm font-bold" @click="router.push('/user/freight')">预估运费</button>
        <button class="p-3 rounded-xl bg-surface-container hover:bg-surface-container-high text-sm font-bold" @click="router.push('/user/parcels?status=10')">待入库</button>
        <button class="p-3 rounded-xl bg-surface-container hover:bg-surface-container-high text-sm font-bold" @click="router.push('/user/orders?status=40')">待付款</button>
        <button class="p-3 rounded-xl bg-surface-container hover:bg-surface-container-high text-sm font-bold" @click="router.push('/user/orders?status=80')">已完成</button>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
const router = useRouter()
</script>
