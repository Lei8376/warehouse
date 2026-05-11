<template>
  <div class="min-h-screen bg-background flex">
    <!-- Sidebar: teal/slate brand for agent role -->
    <aside class="h-screen w-64 fixed left-0 top-0 flex flex-col p-4 bg-slate-800 text-white z-40">
      <!-- Logo -->
      <div class="px-3 py-4 mb-6 flex items-center gap-3">
        <div class="w-10 h-10 bg-teal-500 rounded-xl flex items-center justify-center shadow-lg shadow-teal-500/20">
          <span class="material-symbols-outlined text-white icon-filled text-xl">business</span>
        </div>
        <div>
          <h1 class="text-base font-extrabold tracking-tight text-white leading-none">集运管家</h1>
          <p class="text-[9px] text-slate-400 uppercase tracking-widest mt-0.5">货代工作台</p>
        </div>
      </div>

      <!-- Nav -->
      <nav class="flex-1 space-y-0.5 overflow-y-auto">
        <button v-for="item in navItems" :key="item.to"
          @click="router.push(item.to)"
          :class="['w-full flex items-center gap-3 px-4 py-2.5 rounded-xl text-sm font-medium transition-all duration-200 text-left',
            isActive(item.to)
              ? 'bg-teal-500 text-white shadow-lg shadow-teal-500/20'
              : 'text-slate-400 hover:text-white hover:bg-slate-700']">
          <span :class="['material-symbols-outlined text-lg', isActive(item.to) ? 'icon-filled' : '']">
            {{ item.icon }}
          </span>
          <span>{{ item.label }}</span>
        </button>
      </nav>

      <!-- Bottom -->
      <div class="pt-4 border-t border-slate-700 space-y-0.5">
        <div class="px-4 py-2.5 flex items-center gap-3">
          <div class="w-8 h-8 bg-teal-500/20 rounded-full flex items-center justify-center">
            <span class="material-symbols-outlined text-teal-400 text-sm icon-filled">business</span>
          </div>
          <div class="flex-1 min-w-0">
            <p class="text-sm font-bold text-white truncate">{{ authStore.userInfo?.username || '货代账号' }}</p>
            <p class="text-[10px] text-slate-500">货代</p>
          </div>
        </div>
        <button @click="handleLogout"
          class="w-full flex items-center gap-3 px-4 py-2.5 rounded-xl text-sm font-medium text-slate-400 hover:text-red-400 hover:bg-slate-700 transition-all">
          <span class="material-symbols-outlined text-lg">logout</span>退出登录
        </button>
      </div>
    </aside>

    <!-- Content -->
    <main class="ml-64 flex-1 min-h-screen">
      <router-view />
    </main>
  </div>
</template>

<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/store/auth'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const navItems = [
  { to: '/agent/dashboard', icon: 'dashboard',       label: '工作台' },
  { to: '/agent/customers', icon: 'group',            label: '我的用户' },
  { to: '/agent/orders',    icon: 'shopping_bag',     label: '用户订单' },
  { to: '/agent/channel',   icon: 'hub',              label: '渠道定价' },
  { to: '/agent/finance',   icon: 'account_balance',  label: '财务概览' },
]

function isActive(path: string) {
  return route.path === path || route.path.startsWith(path + '/')
}

async function handleLogout() {
  authStore.logout()
  router.push('/login')
}
</script>
