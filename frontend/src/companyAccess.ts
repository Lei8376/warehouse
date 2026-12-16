export type CompanyModule = 'SHIPPING' | 'FINANCE' | 'PERSONNEL'

export const companyModules: { key: CompanyModule; label: string; description: string }[] = [
  { key: 'SHIPPING', label: '集运发货', description: '入库、出库、报价收款、发货和业务配置' },
  { key: 'FINANCE', label: '财务管理', description: '收入流水、财务记录和服务商账单' },
  { key: 'PERSONNEL', label: '人员权限', description: '用户管理和授权' },
]

export function adminModule(path: string): CompanyModule | undefined {
  if (path === '/admin' || path === '/admin/account') return
  if (['/admin/users','/admin/staff','/admin/customers'].includes(path)) return 'PERSONNEL'
  if (path === '/admin/reconcile' || path.startsWith('/admin/finance/')) return 'FINANCE'
  return 'SHIPPING'
}

export function adminHome(modules: CompanyModule[] = []) {
  if (modules.includes('SHIPPING')) return '/admin/package-inbound'
  if (modules.includes('FINANCE')) return '/admin/finance/income'
  if (modules.includes('PERSONNEL')) return '/admin/users'
  return '/admin/account'
}
