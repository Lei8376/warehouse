import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { ElMessage } from 'element-plus'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/auth/LoginView.vue'),
    meta: { requiresAuth: false },
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/auth/RegisterView.vue'),
    meta: { requiresAuth: false },
  },

  // 管理员后台
  {
    path: '/admin',
    component: () => import('@/components/layout/AdminLayout.vue'),
    meta: { requiresAuth: true, roles: ['ADMIN'] },
    children: [
      { path: '', redirect: 'package-inbound' },

      { path: 'package-sign', name: 'AdminPackageSign', component: () => import('@/views/admin/ops/PackageSignView.vue') },
      { path: 'package-inbound', name: 'AdminPackageInbound', component: () => import('@/views/admin/wms/PackageInboundView.vue') },
      { path: 'order-list', name: 'AdminOrderList', component: () => import('@/views/admin/ops/OrderListView.vue') },
      { path: 'warehouse-manage', name: 'AdminWarehouseManage', component: () => import('@/views/admin/wms/WarehouseManageView.vue') },
      { path: 'warehouse-config', name: 'AdminWarehouseConfig', component: () => import('@/views/admin/wms/WarehouseManageView.vue') },

      { path: 'channels', name: 'AdminChannel', component: () => import('@/views/admin/channel/ChannelView.vue') },
      { path: 'dict', name: 'AdminDict', component: () => import('@/views/admin/dict/DictView.vue') },
      { path: 'providers', name: 'AdminProviders', component: () => import('@/views/admin/settings/ProvidersView.vue') },
      { path: 'config-center', name: 'AdminConfigCenter', component: () => import('@/views/admin/settings/ConfigCenterView.vue') },
      { path: 'users', name: 'AdminUsers', component: () => import('@/views/admin/users/UserManageView.vue') },

      // 旧地址兼容
      { path: 'parcels', redirect: '/admin/package-inbound' },
      { path: 'abnormal', redirect: '/admin/order-list' },
      { path: 'tracking-list', redirect: '/admin/order-list' },
      { path: 'scan', redirect: '/admin/package-inbound' },
      { path: 'pick-pack', redirect: '/admin/order-list' },
    ],
  },

  // 货代后台
  {
    path: '/agent',
    component: () => import('@/components/layout/AgentLayout.vue'),
    meta: { requiresAuth: true, roles: ['AGENT'] },
    children: [
      { path: '', redirect: 'dashboard' },
      { path: 'dashboard', name: 'AgentDashboard', component: () => import('@/views/agent/AgentDashboardView.vue') },
      { path: 'customers', name: 'AgentCustomers', component: () => import('@/views/agent/AgentCustomersView.vue') },
      { path: 'orders',    name: 'AgentOrders',    component: () => import('@/views/agent/AgentOrdersView.vue') },
      { path: 'channel',   name: 'AgentChannel',   component: () => import('@/views/agent/AgentChannelView.vue') },
      { path: 'finance',   name: 'AgentFinance',   component: () => import('@/views/agent/AgentFinanceView.vue') },
    ],
  },

  // 用户端
  {
    path: '/user',
    component: () => import('@/components/layout/UserLayout.vue'),
    meta: { requiresAuth: true, roles: ['USER', 'AGENT', 'ADMIN'] },
    children: [
      { path: '', redirect: 'home' },
      { path: 'home',     name: 'UserHome',     component: () => import('@/views/user/HomeView.vue') },
      { path: 'orders',   name: 'UserOrders',   component: () => import('@/views/user/order/OrderListView.vue') },
      { path: 'forecast', name: 'UserForecast', component: () => import('@/views/user/parcel/ParcelForecastView.vue') },
      { path: 'parcels',  name: 'UserParcels',  component: () => import('@/views/user/parcel/ParcelApplyListView.vue') },
      { path: 'pack/apply', name: 'UserPackApply', component: () => import('@/views/user/pack/PackApplyView.vue') },
      { path: 'freight',  name: 'UserFreight',  component: () => import('@/views/user/FreightView.vue') },
      { path: 'address',  name: 'UserAddress',  component: () => import('@/views/user/address/AddressBookView.vue') },
      { path: 'tracking', name: 'UserTracking', component: () => import('@/views/user/TrackingView.vue') },
      { path: 'abnormal', name: 'UserAbnormal', component: () => import('@/views/user/AbnormalView.vue') },
    ],
  },

  { path: '/', redirect: '/login' },
  { path: '/:pathMatch(.*)*', redirect: '/login' },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to, _from, next) => {
  const token = localStorage.getItem('access_token')
  const userInfo = JSON.parse(localStorage.getItem('user_info') || 'null')

  if (to.meta.requiresAuth === false) {
    next()
    return
  }

  if (!token || !userInfo) {
    next('/login')
    return
  }

  const allowedRoles = to.meta.roles as string[] | undefined
  if (allowedRoles && allowedRoles.length > 0 && !allowedRoles.includes(userInfo.role)) {
    ElMessage.error('无权限访问该页面')
    const role = userInfo.role
    if (role === 'ADMIN') next('/admin')
    else if (role === 'AGENT') next('/agent/dashboard')
    else next('/user/home')
    return
  }

  next()
})

export default router
