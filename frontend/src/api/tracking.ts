import request from './request'

export const trackingApi = {
  // User — query by tracking number or shipment number
  query: (no: string) => request.get('/user/tracking/query', { params: { no } }),
  mySummary: () => request.get('/user/tracking/my/summary'),
  byOrder: (orderId: number) => request.get(`/user/tracking/${orderId}`),
  syncByOrder: (orderId: number) => request.post(`/user/tracking/${orderId}/sync`),
}
