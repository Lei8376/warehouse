<template>
  <div class="min-h-screen bg-background flex">
    <!-- Sidebar -->
    <aside class="h-screen w-64 fixed left-0 top-0 flex flex-col p-4 bg-slate-900 text-white z-40">
      <!-- Logo -->
      <div class="px-3 py-4 mb-6 flex items-center gap-3">
        <div class="w-10 h-10 bg-primary rounded-xl flex items-center justify-center shadow-primary-sm">
          <span class="material-symbols-outlined text-white icon-filled text-xl">package_2</span>
        </div>
        <div>
          <h1 class="text-base font-extrabold tracking-tight text-white leading-none">集运管家</h1>
          <p class="text-[9px] text-slate-400 uppercase tracking-widest mt-0.5">Admin Console</p>
        </div>
      </div>

      <!-- Nav Groups -->
      <nav class="flex-1 space-y-4 overflow-y-auto">
        <div v-for="group in navGroups" :key="group.label">
          <p class="text-[9px] text-slate-500 uppercase tracking-widest font-bold px-4 mb-1.5">{{ group.label }}</p>
          <div class="space-y-0.5">
            <button v-for="item in group.items" :key="item.to"
              @click="router.push(item.to)"
              :class="['w-full flex items-center gap-3 px-4 py-2.5 rounded-xl text-sm font-medium transition-all duration-200 text-left',
                isActive(item.to)
                  ? 'bg-primary text-white shadow-primary-sm'
                  : 'text-slate-400 hover:text-white hover:bg-slate-800']">
              <span :class="['material-symbols-outlined text-lg', isActive(item.to) ? 'icon-filled' : '']">
                {{ item.icon }}
              </span>
              <span>{{ item.label }}</span>
            </button>
          </div>
        </div>
      </nav>

      <!-- Bottom -->
      <div class="pt-4 border-t border-slate-800 space-y-0.5">
        <div class="px-4 py-2.5 flex items-center gap-3">
          <div class="w-8 h-8 bg-primary/20 rounded-full flex items-center justify-center">
            <span class="material-symbols-outlined text-primary text-sm icon-filled">admin_panel_settings</span>
          </div>
          <div class="flex-1 min-w-0">
            <p class="text-sm font-bold text-white truncate">{{ authStore.userInfo?.username || 'admin' }}</p>
            <p class="text-[10px] text-slate-500">系统管理员</p>
          </div>
        </div>
        <button @click="handleLogout" class="w-full flex items-center gap-3 px-4 py-2.5 rounded-xl text-sm font-medium text-slate-400 hover:text-red-400 hover:bg-slate-800 transition-all">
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

const navGroups = [
  {
    label: '订单操作',
    items: [
      { to: '/admin/order-list',         icon: 'assignment',      label: '订单管理' },
      { to: '/admin/order-list?status=PENDING_PICK', icon: 'inventory', label: '待拣货' },
      { to: '/admin/order-list?status=PENDING_PACK', icon: 'inventory_2', label: '待打包' },
      { to: '/admin/order-list?status=PENDING_QUOTE', icon: 'request_quote', label: '待报价' },
      { to: '/admin/order-list?status=PENDING_PAY', icon: 'payments', label: '待支付' },
      { to: '/admin/waybills',           icon: 'inventory_2',     label: '运单管理' },
      { to: '/admin/issues',             icon: 'report_problem',  label: '客户问题件' },
      { to: '/admin/claims',             icon: 'gavel',           label: '服务商索赔' },
      { to: '/admin/tracking',           icon: 'timeline',        label: '跟踪轨迹' },
      { to: '/admin/tax-review',         icon: 'assignment_ind',  label: '税号审查' },
      { to: '/admin/pipeline',           icon: 'factory',         label: '流水线操作' },
      { to: '/admin/container-outbound', icon: 'local_shipping',  label: '装柜出库' },
      { to: '/admin/bulk-management',    icon: 'stacks',          label: '批量管理' },
    ],
  },
  {
    label: '集运操作',
    items: [
      { to: '/admin/package-sign',      icon: 'fact_check',       label: '签收包裹' },
      { to: '/admin/package-inbound',   icon: 'qr_code_scanner',  label: '包裹入库' },
      { to: '/admin/package-transfer',  icon: 'swap_horiz',       label: '包裹转移' },
      { to: '/admin/package-return',    icon: 'assignment_return',label: '包裹退货' },
      { to: '/admin/warehouse-config',  icon: 'shelves',          label: '仓库管理' },
    ],
  },
  {
    label: '作业工具',
    items: [
      { to: '/admin/weigh',     icon: 'scale',           label: '称重出库' },
      { to: '/admin/shipment',  icon: 'package_2',       label: '发货管理' },
    ],
  },
  {
    label: '销售',
    items: [
      { to: '/admin/users',     icon: 'group',           label: '客户资料' },
      { to: '/admin/agents',    icon: 'business',        label: '货代管理' },
    ],
  },
  {
    label: '财务',
    items: [
      { to: '/admin/finance/income',  icon: 'payments',     label: '收款记录' },
      { to: '/admin/finance/payment', icon: 'account_balance', label: '付款记录' },
      { to: '/admin/reconcile',       icon: 'receipt_long', label: '服务商对账' },
    ],
  },
  {
    label: '设置',
    items: [
      { to: '/admin/channels',  icon: 'hub',         label: '运输方式管理' },
      { to: '/admin/providers', icon: 'warehouse',   label: '服务商管理' },
      { to: '/admin/config-center', icon: 'settings', label: '配置中心' },
      { to: '/admin/dict',      icon: 'tune',        label: '基础数据' },
    ],
  },
]

function isActive(to: string) {
  const [path, query = ''] = to.split('?')
  if (route.path !== path && !route.path.startsWith(path + '/')) return false
  const status = new URLSearchParams(query).get('status')
  if (status) return route.query.status === status
  return !route.query.status
}

async function handleLogout() {
  authStore.logout()
  router.push('/login')
}
</script>
