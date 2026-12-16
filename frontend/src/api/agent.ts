import request from './request'

// ====== 货代控制台（AGENT角色）======

export const agentApi = {
  /** 获取我的货代资料 */
  getProfile: () => request.get('/agent/profile'),

  /** 我的用户列表 */
  getCustomers: (params?: { current?: number; size?: number; keyword?: string }) =>
    request.get('/agent/customers', { params }),

  /** 用户订单列表 */
  getOrders: (params?: Record<string, unknown>) =>
    request.get('/agent/orders', { params }),

  /** 可用渠道列表 */
  getChannels: () => request.get('/agent/channels'),

  /** 设置加价规则 */
  setPriceRule: (data: { channelId: number; markupType: string; markupValue: number }) =>
    request.post('/agent/channel/price-rule', data),

  /** 获取我的加价规则 */
  getPriceRules: () => request.get('/agent/channel/price-rules'),
}

// ====== 管理员货代管理（ADMIN角色）======

export const adminAgentApi = {
  /** 创建货代（为指定用户绑定货代身份） */
  createAgent: (data: {
    userId: number
    companyName: string
    contactName?: string
    contactPhone?: string
    settlementRate?: number
    remark?: string
  }) => request.post(`/admin/agent/create?userId=${data.userId}`, data),

  /** 货代列表 */
  listAgents: (params?: { current?: number; size?: number; keyword?: string }) =>
    request.get('/admin/agent/list', { params }),
}
