import request from './request'

export const channelApi = {
  // 管理员
  list: () => request.get('/admin/channel/list'),
  listChannels: () => request.get('/admin/channel/list'),
  create: (data: any) => request.post('/admin/channel', data),
  createChannel: (data: any) => request.post('/admin/channel', data),
  update: (id: number, data: any) => request.put(`/admin/channel/${id}`, data),
  updateChannel: (id: number, data: any) => request.put(`/admin/channel/${id}`, data),
  toggle: (id: number, enabled: boolean) => request.put(`/admin/channel/${id}/status/${enabled ? 1 : 0}`),
  toggleStatus: (id: number, status: number) => request.put(`/admin/channel/${id}/status/${status}`),
  savePriceRules: (data: any) => request.post('/admin/channel/price-rules', data),
  getPriceRules: (channelId: number) => request.get(`/admin/channel/${channelId}/price-rules`),

  // 货代
  agentListChannels: () => request.get('/agent/channel/list'),
  setPriceRule: (data: any) => request.post('/agent/channel/price-rule', data),
  myPriceRules: () => request.get('/agent/channel/price-rules'),
}
