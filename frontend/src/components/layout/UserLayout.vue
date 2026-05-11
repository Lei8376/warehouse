<template>
  <div class="min-h-screen bg-background flex">
    <!-- Sidebar -->
    <aside class="hidden md:flex h-screen w-64 fixed left-0 top-0 flex-col p-4 bg-surface-container-low border-r border-outline-variant/20 z-40">
      <!-- Logo -->
      <div class="px-3 py-4 mb-6 flex items-center gap-3">
        <div class="w-10 h-10 bg-primary rounded-xl flex items-center justify-center shadow-primary-sm">
          <span class="material-symbols-outlined text-white icon-filled text-xl">package_2</span>
        </div>
        <div>
          <h1 class="text-base font-extrabold tracking-tight text-primary leading-none">集运管家</h1>
          <p class="text-[9px] text-outline uppercase tracking-widest mt-0.5">Digital Concierge</p>
        </div>
      </div>

      <!-- Nav -->
      <nav class="flex-1 space-y-0.5 overflow-y-auto">
        <button v-for="item in navItems" :key="item.to"
          @click="router.push(item.to)"
          :class="['nav-item w-full', isActive(item.to) ? 'active' : '']">
          <span class="material-symbols-outlined text-xl">{{ item.icon }}</span>
          <span>{{ item.label }}</span>
        </button>
      </nav>

      <!-- Bottom -->
      <div class="pt-4 border-t border-outline-variant/20 space-y-0.5">
        <div class="nav-item">
          <span class="material-symbols-outlined text-xl">person_outline</span>
          <div class="flex-1 min-w-0">
            <p class="text-sm font-bold text-on-surface truncate">{{ authStore.userInfo?.username || '用户' }}</p>
            <p class="text-[10px] text-outline">普通用户</p>
          </div>
        </div>
        <button @click="handleLogout" class="nav-item w-full hover:text-error hover:bg-error-container/20">
          <span class="material-symbols-outlined text-xl">logout</span>
          <span>退出登录</span>
        </button>
      </div>
    </aside>

    <!-- Content -->
    <main class="md:ml-64 flex-1 min-h-screen pb-20 md:pb-0">
      <router-view />
    </main>
    <nav class="md:hidden fixed bottom-0 inset-x-0 bg-surface-container-lowest border-t border-outline-variant/20 z-40">
      <div class="grid grid-cols-4">
        <button
          v-for="item in mobileNavItems"
          :key="item.to"
          @click="router.push(item.to)"
          class="py-2 flex flex-col items-center gap-1 text-[11px]"
          :class="isActive(item.to) ? 'text-primary' : 'text-on-surface-variant'"
        >
          <span class="material-symbols-outlined text-xl">{{ item.icon }}</span>
          <span>{{ item.label }}</span>
        </button>
      </div>
    </nav>
  </div>
</template>

<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/store/auth'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const navItems = [
  { to: '/user/home',      icon: 'home',           label: '首页' },
  { to: '/user/orders',    icon: 'shopping_bag',   label: '我的订单' },
  { to: '/user/forecast',  icon: 'inventory_2',    label: '包裹预报' },
  { to: '/user/parcels',   icon: 'inventory',      label: '我的包裹' },
  { to: '/user/freight',   icon: 'calculate',      label: '运费试算' },
  { to: '/user/address',   icon: 'location_on',    label: '收货地址' },
  { to: '/user/tracking',  icon: 'local_shipping', label: '物流查询' },
  { to: '/user/abnormal',  icon: 'report_problem', label: '异常件' },
]
const mobileNavItems = [
  { to: '/user/home', icon: 'home', label: '首页' },
  { to: '/user/forecast', icon: 'add_box', label: '寄件/预报' },
  { to: '/user/parcels', icon: 'inventory', label: '包裹' },
  { to: '/user/orders', icon: 'person', label: '我的' },
]

function isActive(path: string) {
  return route.path === path || route.path.startsWith(path + '/')
}

async function handleLogout() {
  authStore.logout()
  router.push('/login')
}
</script>
