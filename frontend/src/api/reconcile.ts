import request from './request'

export const reconcileApi = {
  createBill: (data: object) => request.post('/admin/reconcile/bill/create', data),
  reconcile: (billId: number) => request.post(`/admin/reconcile/bill/${billId}/reconcile`),
  billList: (params?: object) => request.get('/admin/reconcile/bill/list', { params }),
  billItems: (billId: number) => request.get(`/admin/reconcile/bill/${billId}/items`),
  billResult: (billId: number) => request.get(`/admin/reconcile/bill/${billId}/result`),
}
