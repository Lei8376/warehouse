import request from './request'

export interface ReturnAddress {
  recipient: string
  phone: string
  address: string
}

export interface CancellationParcel {
  parcelId: number
  trackingNo: string
  stage: 'ON_SHELF' | 'PICKED' | 'PACKED'
}

export type DestinationChoice = 'STORE' | 'RETURN'

export const cancellationLabels: Record<string, string> = {
  ON_SHELF: '仍在库位', PICKED: '已拣货下架', PACKED: '已封箱，需拆箱',
  KEPT: '继续留仓', AWAIT_RESTOCK: '待重新入库', RESTOCKED: '已重新入库',
  AWAIT_REMOVAL: '待报价', AWAIT_QUOTE: '待报价', AWAIT_PAYMENT: '待支付退货运费',
  READY_TO_RETURN: '已收款，待寄出', RETURNED: '已寄出',
}

export type WorkQueue = 'PENDING' | 'RESTOCK' | 'RETURNS' | 'QUOTE' | 'PAYMENT' | 'DISPATCH' | 'HISTORY' | 'RETURNED'

export interface ReturnListFilters {
  customer?: string
  dateFrom?: string
  dateTo?: string
}

export const parcelCancellationApi = {
  options: (id: number) => request.get('/user/order/' + id + '/cancel-options'),
  cancel: (id: number, parcels: { parcelId: number; action: DestinationChoice }[], destination: ReturnAddress) =>
    request.post('/user/order/' + id + '/cancel', { parcels, destination }),
  requestReturn: (id: number, address: ReturnAddress) => request.post('/user/parcel/' + id + '/return', address),
  reportPayment: (id: number, reference: string) => request.post('/user/parcel-cancellations/' + id + '/payment-report', { reference }),
  mine: (current: number) => request.get('/user/parcel-cancellations', { params: { current } }),
  list: (current: number, keyword: string, queue: WorkQueue, warehouse: string, size: number, filters: ReturnListFilters) =>
    request.get('/admin/ops/parcel-cancellations', { params: { current, size, keyword, queue, warehouse, ...filters } }),
  repackLabel: (id: number) => request.get('/admin/ops/parcel-cancellations/' + id + '/label'),
  operate: (id: number, operation: Record<string, unknown>) => request.post('/admin/ops/parcel-cancellations/' + id + '/operate', operation),
}
