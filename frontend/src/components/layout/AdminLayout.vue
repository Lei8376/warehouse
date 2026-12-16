<template>
  <div class="min-h-screen bg-background" @keydown.esc="mobileNavOpen = false">
    <header class="sticky top-0 z-30 flex items-center gap-3 bg-slate-900 px-4 py-2 text-white md:hidden">
      <button type="button" class="rounded-lg px-2 py-1 hover:bg-slate-800" aria-controls="admin-sidebar"
        :aria-expanded="mobileNavOpen" @click="mobileNavOpen = !mobileNavOpen">菜单</button>
      <span class="flex-1 text-sm font-semibold">集运管家</span>
      <RouterLink to="/admin/account" aria-label="个人设置" class="rounded-lg px-2 py-1 text-sm hover:bg-slate-800">个人设置</RouterLink>
    </header>
    <button v-if="mobileNavOpen" type="button" aria-label="关闭后台导航"
      class="fixed inset-0 z-30 bg-black/50 md:hidden" @click="mobileNavOpen = false" />
    <!-- Sidebar -->
    <aside id="admin-sidebar" :class="mobileNavOpen ? 'flex' : 'hidden'"
      class="fixed bottom-0 left-0 top-0 z-40 w-64 flex-col bg-slate-900 p-4 text-white md:flex">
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
      <nav aria-label="后台导航" class="flex-1 space-y-2 overflow-y-auto">
        <div v-for="group in visibleGroups" :key="group.label">
          <button type="button"
            :aria-expanded="openGroup === group.label"
            :aria-controls="`admin-nav-${group.icon}`"
            :class="['flex w-full items-center gap-3 rounded-xl px-4 py-2.5 text-left text-sm font-semibold hover:bg-slate-800',
              activeGroup === group.label ? 'text-white' : 'text-slate-300']"
            @click="openGroup = openGroup === group.label ? '' : group.label">
            <span aria-hidden="true" class="material-symbols-outlined text-lg">{{ group.icon }}</span>
            <span class="flex-1">{{ group.label }}</span>
            <span v-if="openGroup !== group.label && pending(group.items)" class="work-count">{{ pending(group.items) }}</span>
            <span aria-hidden="true" :class="['material-symbols-outlined text-lg text-slate-400',
              { 'rotate-180': openGroup === group.label }]">expand_more</span>
          </button>
          <div v-show="openGroup === group.label" :id="`admin-nav-${group.icon}`"
            class="ml-5 mt-1 space-y-0.5 border-l border-slate-700 pl-2">
            <RouterLink v-for="item in group.items" :key="item.to" :to="item.to" @click="mobileNavOpen = false"
              :class="['w-full flex items-center gap-3 px-4 py-2.5 rounded-xl text-sm font-medium transition-all duration-200 text-left',
                isActive(item.to)
                  ? 'bg-primary text-white shadow-primary-sm'
                  : 'text-slate-400 hover:text-white hover:bg-slate-800']">
              <span aria-hidden="true" :class="['material-symbols-outlined text-lg', isActive(item.to) ? 'icon-filled' : '']">
                {{ item.icon }}
              </span>
              <span>{{ item.label }}</span>
              <span v-if="pendingCount(item.to)" class="work-count ml-auto">{{ pendingCount(item.to) }}</span>
            </RouterLink>
          </div>
        </div>
      </nav>

      <!-- Bottom -->
      <div class="pt-4 border-t border-slate-800 space-y-0.5">
        <RouterLink to="/admin/account" aria-label="个人设置" @click="mobileNavOpen = false"
          :class="['flex items-center gap-3 rounded-xl px-4 py-2.5 hover:bg-slate-800', route.path === '/admin/account' ? 'bg-slate-800' : '']">
          <div class="w-8 h-8 bg-primary/20 rounded-full flex items-center justify-center">
            <span class="material-symbols-outlined text-primary text-sm icon-filled">admin_panel_settings</span>
          </div>
          <div class="flex-1 min-w-0">
            <p class="text-sm font-bold text-white truncate">{{ authStore.userInfo?.realName || authStore.userInfo?.username || 'admin' }}</p>
            <p class="text-[10px] text-slate-500">{{ authStore.role === 'ADMIN' ? '公司管理员' : '公司员工' }}</p>
          </div>
          <span class="material-symbols-outlined text-sm text-slate-400" aria-hidden="true">chevron_right</span>
        </RouterLink>
        <button @click="authStore.logout" class="w-full flex items-center gap-3 px-4 py-2.5 rounded-xl text-sm font-medium text-slate-400 hover:text-red-400 hover:bg-slate-800 transition-all">
          <span class="material-symbols-outlined text-lg">logout</span>退出登录
        </button>
      </div>
    </aside>

    <!-- Content -->
    <main class="min-h-screen min-w-0 md:ml-64">
      <div v-if="!route.meta.settings && !['AdminInStock', 'AdminPackageInbound', 'AdminPackageReturn', 'AdminOrderList', 'AdminPacking', 'AdminQuoteQueue', 'AdminPaymentQueue', 'AdminReceiptHistory', 'AdminShipmentHistory'].includes(String(route.name))" class="mx-4 mb-3 flex min-h-10 flex-wrap items-center gap-x-3 gap-y-1 border-b border-surface-container-high py-2 text-xs">
        <span class="whitespace-nowrap text-on-surface-variant">当前仓库</span>
        <template v-if="canShip">
          <select :value="station.currentCode" aria-label="当前仓库"
            class="h-7 max-w-[14rem] rounded-md border border-slate-300 bg-white py-0 pl-2 pr-7 text-xs font-medium"
            :disabled="station.loading || station.locked || !station.activeWarehouses.length"
            @change="station.select(($event.target as HTMLSelectElement).value)">
            <option value="" disabled>{{ station.loading ? '加载中…' : station.activeWarehouses.length ? '选择仓库' : '暂无可用仓库' }}</option>
            <option v-for="warehouse in station.activeWarehouses" :key="warehouse.code" :value="warehouse.code">
              {{ warehouse.name || warehouse.code }}
            </option>
          </select>
          <button v-if="station.failed" type="button" class="text-primary" @click="station.load(true)">重试</button>
        </template>
        <span v-else class="text-on-surface-variant">无仓库操作权限</span>
      </div>
      <router-view />
    </main>
  </div>
</template>

<script setup lang="ts">
import { adminOpsApi } from "@/api/adminOps"
import { computed, ref, watch, onUnmounted } from 'vue'
import type { CompanyModule } from '@/companyAccess'
import { useRoute } from 'vue-router'
import { useAuthStore } from '@/store/auth'
import { useWarehouseStationStore } from '@/store/warehouseStation'
import { useWarehouseWorkflowStore } from '@/store/warehouseWorkflow'

const route = useRoute()
const authStore = useAuthStore()
const workflow = useWarehouseWorkflowStore()
const station = useWarehouseStationStore()
const canShip = computed(() => authStore.userInfo?.modules?.includes('SHIPPING') === true)
const counts = ref<Record<string, number>>({})
const taskQueues = new Set([
  'package-sign', 'package-inbound', 'package-return', 'order-list', 'packing',
  'quote-queue', 'payment-queue', 'shipment',
])
function pendingCount(path: string) {
  const queue = path.slice('/admin/'.length)
  const count = counts.value[queue] ?? 0
  return taskQueues.has(queue) && count > 0 ? count : 0
}
function pending(items: { to: string }[]) {
  return items.reduce((total, item) => total + pendingCount(item.to), 0)
}
let countVersion = 0
let countTimer: number | undefined
async function updateCounts() {
  const version = ++countVersion
  if (!canShip.value) { counts.value = {}; return }
  try {
    const { data } = await adminOpsApi.workCounts(station.currentCode || undefined)
    if (version === countVersion) counts.value = data
  } catch {
    // Keep the last confirmed counts and retry on the next refresh.
  }
}

function scheduleCountsRefresh() {
  ++countVersion
  if (countTimer !== undefined) return
  countTimer = window.setTimeout(() => {
    countTimer = undefined
    void updateCounts()
  }, 60)
}

function refreshVisibleCounts() {
  if (!document.hidden) scheduleCountsRefresh()
}

watch([canShip, () => station.currentCode], () => {
  counts.value = {}
  scheduleCountsRefresh()
}, { immediate: true })
watch(() => route.path, scheduleCountsRefresh)
const timer = window.setInterval(refreshVisibleCounts, 60000)
window.addEventListener('warehouse-counts', scheduleCountsRefresh)
document.addEventListener('visibilitychange', refreshVisibleCounts)
onUnmounted(() => {
  ++countVersion
  window.clearTimeout(countTimer)
  window.clearInterval(timer)
  window.removeEventListener('warehouse-counts', scheduleCountsRefresh)
  document.removeEventListener('visibilitychange', refreshVisibleCounts)
})
const mobileNavOpen = ref(false)
const openGroup = ref('')

interface NavGroup {
  label: string
  module: CompanyModule
  icon: string
  items: { to: string; icon: string; label: string }[]
}

const navGroups: NavGroup[] = [
  {
    label: '入库',
    module: 'SHIPPING',
    icon: 'move_to_inbox',
    items: [
      { to: '/admin/package-sign', icon: 'fact_check', label: '签收' },
      { to: '/admin/package-inbound', icon: 'qr_code_scanner', label: '包裹入库' },
      { to: '/admin/in-stock', icon: 'inventory_2', label: '已入库' },
      { to: '/admin/package-return', icon: 'assignment_return', label: '退货与回库' },
    ],
  },
  {
    label: '出库',
    module: 'SHIPPING',
    icon: 'outbox',
    items: [
      { to: '/admin/order-list', icon: 'checklist', label: '拣货与合包' },
      { to: '/admin/packing', icon: 'package_2', label: '已打包包裹' },
    ],
  },
  {
    label: '付款',
    module: 'SHIPPING',
    icon: 'payments',
    items: [
      { to: '/admin/quote-queue', icon: 'price_check', label: '待报价' },
      { to: '/admin/payment-queue', icon: 'pending_actions', label: '待付款 / 确认到账' },
      { to: '/admin/receipt-history', icon: 'receipt_long', label: '人工收款记录' },
    ],
  },
  {
    label: '发货',
    module: 'SHIPPING',
    icon: 'local_shipping',
    items: [
      { to: '/admin/shipment', icon: 'pending_actions', label: '取号与扫码出库' },
      { to: '/admin/shipment-history', icon: 'receipt_long', label: '发货记录' },
      { to: '/admin/tracking', icon: 'timeline', label: '物流跟踪' },
      { to: '/admin/claims', icon: 'gavel', label: '服务商索赔' },
    ],
  },
  {
    label: '配置',
    module: 'SHIPPING',
    icon: 'settings',
    items: [
      { to: '/admin/warehouse-config', icon: 'shelves', label: '仓库配置' },
      { to: '/admin/channels', icon: 'local_shipping', label: '运输线路' },
      { to: '/admin/packaging', icon: 'inventory_2', label: '包装配置' },
      { to: '/admin/services', icon: 'add_box', label: '增值服务' },
      { to: '/admin/config-center', icon: 'tune', label: '业务设置' },
      { to: '/admin/dict', icon: 'checklist', label: '基础数据' },
      { to: '/admin/providers', icon: 'settings', label: '接口配置' },
    ],
  },
  {
    label: '财务管理',
    module: 'FINANCE',
    icon: 'account_balance',
    items: [
      { to: '/admin/finance/income', icon: 'account_balance_wallet', label: '财务收入流水' },
      { to: '/admin/finance/payment', icon: 'account_balance', label: '财务付款记录' },
      { to: '/admin/reconcile', icon: 'fact_check', label: '服务商对账' },
    ],
  },
  {
    label: '人员与客户',
    module: 'PERSONNEL',
    icon: 'group',
    items: [
      { to: '/admin/customers', icon: 'person', label: '客户管理' },
      { to: '/admin/agents', icon: 'business', label: '货代管理' },
      { to: '/admin/staff', icon: 'group', label: '员工管理' },
      { to: '/admin/users', icon: 'manage_accounts', label: '角色权限' },
    ],
  },
]

const visibleGroups = computed(() => {
  const modules = authStore.userInfo?.modules || []
  return navGroups.map(group => ({
    ...group,
    items: group.items.filter(item => modules.includes(item.to === '/admin/agents' ? 'SHIPPING' : group.module)
      && (item.to !== '/admin/package-sign' || workflow.packageSignEnabled === true)
      && (item.to !== '/admin/providers' || authStore.isAdmin)),
  })).filter(group => group.items.length)
})

watch(canShip, allowed => {
  if (allowed) {
    void workflow.loadPackageSign().catch(() => {})
    void station.load(true)
  }
}, { immediate: true })

watch(() => route.path, (_, previous) => {
  if (canShip.value && previous.startsWith('/admin/warehouse-')) void station.load(true)
})

function isActive(path: string) {
  return route.path === path || route.path.startsWith(path + '/')
}

const activeGroup = computed(() => visibleGroups.value.find(group =>
  group.items.some(item => isActive(item.to)),
)?.label ?? '')

watch([() => route.path, activeGroup], () => {
  mobileNavOpen.value = false
  openGroup.value = activeGroup.value
}, { immediate: true })

</script>
