import { adminHome, adminModule } from '@/companyAccess'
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
    meta: { requiresAuth: true, roles: ['ADMIN', 'COMPANY_STAFF'] },
    children: [
      { path: '', redirect: '/admin/account' },

      // 一期：订单操作
      { path: 'waybills', name: 'AdminWaybills', component: () => import('@/views/admin/wms/ParcelListView.vue') },
      { path: 'issues', name: 'AdminIssues', component: () => import('@/views/admin/abnormal/AbnormalView.vue') },
      { path: 'claims', name: 'AdminClaims', component: () => import('@/views/admin/ClaimsView.vue') },
      { path: 'tracking', name: 'AdminTrackingList', component: () => import('@/views/admin/TrackingListView.vue') },
      { path: 'tax-review', name: 'AdminTaxReview', component: () => import('@/views/admin/TaxReviewView.vue') },
      {
        path: 'pipeline',
        name: 'AdminPipeline',
        component: () => import('@/views/admin/ops/OperationPlaceholderView.vue'),
        meta: {
          placeholderConfig: {
            title: '流水线操作',
            description: '串联待拣货、待打包、称重和发货的流水线工作台，一期先提供入口与作业说明。',
            columns: ['工序单号', '客户', '当前工位', '下一步'],
            bullets: [
              '统一查看提交打包后的作业流转状态。',
              '支持从订单列表进入称重、拍照与发货。',
              '后续可扩展拣货、复核、录像留存等节点。',
            ],
            backendNeeds: [
              '流水线队列查询接口。',
              '工位流转与节点操作日志。',
              '与称重、发货、拍照设备的串联事件。',
            ],
            actions: [
              { label: '进入订单列表', icon: 'assignment', to: '/admin/order-list' },
              { label: '打开称重出库', icon: 'scale', to: '/admin/weigh', primary: false },
            ],
            stats: [
              { label: '当前阶段', value: '一期入口', hint: '先承接作业流转入口' },
              { label: '串联节点', value: '4', hint: '待拣货 / 待打包 / 称重 / 发货' },
              { label: '日志要求', value: '必留痕', hint: '所有操作都需要操作日志' },
            ],
          },
        },
      },
      {
        path: 'container-outbound',
        name: 'AdminContainerOutbound',
        component: () => import('@/views/admin/ops/OperationPlaceholderView.vue'),
        meta: {
          placeholderConfig: {
            title: '装柜出库',
            description: '用于装柜、分配柜号与批量出货，一期先预留列表结构与路由入口。',
            columns: ['柜号', '运单批次', '目的地', '装柜状态'],
            bullets: [
              '支持按柜号归集待出货订单。',
              '后续补充装柜完成、异常回退和打印交接单。',
              '可与发货管理联动生成国际单号。',
            ],
            backendNeeds: [
              '柜号/装柜批次查询与保存接口。',
              '装柜与出货状态联动逻辑。',
              '打印交接清单与操作日志。',
            ],
            actions: [
              { label: '打开发货管理', icon: 'local_shipping', to: '/admin/shipment' },
            ],
            stats: [
              { label: '装柜入口', value: 'Ready', hint: '菜单与路由已就位' },
              { label: '批量出货', value: 'Planned', hint: '等待真实装柜接口' },
              { label: '柜号规则', value: 'ToDo', hint: '后续补唯一编号生成' },
            ],
          },
        },
      },
      {
        path: 'bulk-management',
        name: 'AdminBulkManagement',
        component: () => import('@/views/admin/ops/OperationPlaceholderView.vue'),
        meta: {
          placeholderConfig: {
            title: '批量管理',
            description: '集中处理批量编辑、批量查询、批量导出和批量改单，一期先保留工作台入口。',
            columns: ['批次', '操作类型', '目标数量', '结果'],
            bullets: [
              '承接批量编辑运单、批量创建预报和批量导出。',
              '后续可接入导入模板与任务队列。',
              '所有批量操作应写入操作日志。',
            ],
            backendNeeds: [
              '批量任务执行接口。',
              '异步导入导出任务与状态查询。',
              '批量操作日志与失败明细。',
            ],
            actions: [
              { label: '返回运单管理', icon: 'inventory_2', to: '/admin/waybills' },
            ],
            stats: [
              { label: '预留动作', value: '4+', hint: '编辑 / 导出 / 创建 / 删除' },
              { label: '实现方式', value: 'Task', hint: '建议后续走异步批处理' },
              { label: '关键约束', value: '日志', hint: '所有批量操作都要记录' },
            ],
          },
        },
      },

      // 一期：集运操作
      { path: 'package-list', name: 'AdminPackageList', component: () => import('@/views/admin/ops/PackageListView.vue') },
      { path: 'package-sign', name: 'AdminPackageSign', component: () => import('@/views/admin/ops/PackageSignView.vue') },
      { path: 'package-inbound', name: 'AdminPackageInbound', component: () => import('@/views/admin/wms/PackageInboundView.vue') },
      { path: 'package-transfer', name: 'AdminPackageTransfer', component: () => import('@/views/admin/ops/PackageTransferView.vue') },
      { path: 'package-return', name: 'AdminPackageReturn', component: () => import('@/views/admin/ops/PackageReturnView.vue') },
      { path: 'in-stock', name: 'AdminInStock', component: () => import('@/views/admin/wms/InStockView.vue') },
      { path: 'order-list', name: 'AdminOrderList', component: () => import('@/views/admin/ops/OrderListView.vue'), props: { queue: 'PICK_PACK_QUEUE' } },
      { path: 'packing', name: 'AdminPacking', component: () => import('@/views/admin/ops/OrderListView.vue'), props: { queue: 'PACKED_ORDERS' } },
      { path: 'quote-queue', name: 'AdminQuoteQueue', component: () => import('@/views/admin/ops/OrderListView.vue'), props: { queue: 'PENDING_QUOTE' } },
      { path: 'payment-queue', name: 'AdminPaymentQueue', component: () => import('@/views/admin/ops/OrderListView.vue'), props: { queue: 'PENDING_PAY' } },
      { path: 'receipt-history', name: 'AdminReceiptHistory', component: () => import('@/views/admin/ops/OrderListView.vue'), props: { queue: 'PAYMENT_HISTORY' } },
      { path: 'shipment-history', name: 'AdminShipmentHistory', component: () => import('@/views/admin/ops/OrderListView.vue'), props: { queue: 'SHIPMENT_HISTORY' } },
      { path: 'warehouse-manage', meta: { settings: true }, name: 'AdminWarehouseManage', component: () => import('@/views/admin/wms/WarehouseManageView.vue') },
      { path: 'warehouse-config', meta: { settings: true }, name: 'AdminWarehouseConfig', component: () => import('@/views/admin/wms/WarehouseManageView.vue') },

      // 一期支撑页与兼容路由
      { path: 'weigh', name: 'AdminWeigh', component: () => import('@/views/admin/wms/WeighView.vue') },
      { path: 'shipment', name: 'AdminShipment', component: () => import('@/views/admin/wms/ShipmentView.vue') },
      { path: 'customers', name: 'Customers', component: () => import('@/views/admin/users/UserManageView.vue') },
      { path: 'staff', name: 'Staff', component: () => import('@/views/admin/users/UserManageView.vue') },
      { path: 'packaging', name: 'Packaging', meta: { settings: true }, component: () => import('@/views/admin/settings/PackagingView.vue') },
      { path: 'services', name: 'Services', meta: { settings: true }, component: () => import('@/views/admin/settings/ServicesView.vue') },
      { path: 'channels', meta: { settings: true }, name: 'AdminChannel', component: () => import('@/views/admin/channel/ChannelView.vue') },
      { path: 'reconcile', name: 'AdminReconcile', component: () => import('@/views/admin/reconcile/ReconcileView.vue') },
      { path: 'dict', meta: { settings: true }, name: 'AdminDict', component: () => import('@/views/admin/dict/DictView.vue') },
      { path: 'account', name: 'AdminAccount', component: () => import('@/views/account/AccountSettingsView.vue') },
      { path: 'users', name: 'AdminUsers', component: () => import('@/views/admin/users/UserManageView.vue') },
      { path: 'agents', name: 'AdminAgents', component: () => import('@/views/admin/agents/AgentManageView.vue') },
      { path: 'finance/income', name: 'AdminFinanceIncome', component: () => import('@/views/admin/finance/IncomeView.vue') },
      { path: 'finance/payment', name: 'AdminFinancePayment', component: () => import('@/views/admin/finance/PaymentView.vue') },
      { path: 'providers', meta: { settings: true }, name: 'AdminProviders', component: () => import('@/views/admin/settings/ProvidersView.vue') },
      { path: 'config-center', meta: { settings: true }, name: 'AdminConfigCenter', component: () => import('@/views/admin/settings/ConfigCenterView.vue') },

      // 旧地址兼容
      { path: 'parcels', redirect: '/admin/waybills' },
      { path: 'abnormal', redirect: '/admin/issues' },
      { path: 'tracking-list', redirect: '/admin/tracking' },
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
      { path: '', redirect: '/user/home' },
      { path: 'account', name: 'UserAccount', component: () => import('@/views/account/AccountSettingsView.vue') },
      { path: 'home',     name: 'UserHome',     component: () => import('@/views/user/HomeView.vue') },
      { path: 'notifications', name: 'QuoteNotices', component: () => import('@/views/user/notice/QuoteNoticeView.vue') },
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

router.beforeEach(async (to) => {
  if (to.meta.requiresAuth === false) return true

  const { useAuthStore } = await import('@/store/auth')
  const auth = useAuthStore()
  try {
    const { role, modules } = await auth.verifySession()
    const allowedRoles = to.meta.roles as string[] | undefined
    if (allowedRoles?.length && !allowedRoles.includes(role)) {
      ElMessage.error('无权限访问该页面')
      if (role === 'ADMIN' || role === 'COMPANY_STAFF') return adminHome(modules)
      return role === 'AGENT' ? '/agent/dashboard' : '/user/home'
    }

    if (to.path === '/admin/account' && to.redirectedFrom?.path === '/admin') {
      const home = adminHome(modules)
      if (home !== to.path) return home
    }
    if (to.path === '/admin/providers' && role !== 'ADMIN') return adminHome(modules)
    const required = to.path.startsWith('/admin/') ? adminModule(to.path) : undefined
    if (required && !modules.includes(required)) {
      ElMessage.error('无权限访问该页面')
      return adminHome(modules)
    }
    if (to.name === 'AdminPackageSign') {
      const { useWarehouseWorkflowStore } = await import('@/store/warehouseWorkflow')
      const enabled = await useWarehouseWorkflowStore().loadPackageSign().catch(() => false)
      if (!enabled) return '/admin/package-inbound'
    }
    return true
  } catch {
    auth.clearAuth()
    return '/login'
  }
})

export default router
