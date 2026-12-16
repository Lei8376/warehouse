import request from './request'

export const trackingApi = {
  mySummary: () => request.get('/user/tracking/my/summary'),
  byOrder: (orderId: number) => request.get(`/user/tracking/${orderId}`),
  syncByOrder: (orderId: number) => request.post(`/user/tracking/${orderId}/sync`),

  // Admin
  adminByOrder: (orderId: number) => request.get(`/admin/tracking/${orderId}`),
  adminSync: (orderId: number) => request.post(`/admin/tracking/${orderId}/sync`),
  batchSync: () => request.post('/admin/tracking/batch-sync'),
}
