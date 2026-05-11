import request from './request'

export const trackingApi = {
  // User — query by tracking number or shipment number
  query: (no: string) => request.get('/user/tracking/query', { params: { no } }),
  mySummary: () => request.get('/user/tracking/my/summary'),
  byOrder: (orderId: number) => request.get(`/user/tracking/${orderId}`),
  syncByOrder: (orderId: number) => request.post(`/user/tracking/${orderId}/sync`),

  // Admin
  adminByOrder: (orderId: number) => request.get(`/admin/tracking/${orderId}`),
  adminSync: (orderId: number) => request.post(`/admin/tracking/${orderId}/sync`),
  batchSync: () => request.post('/admin/tracking/batch-sync'),
}
