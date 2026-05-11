import request from './request'

// ========== 包裹相关 API（对齐后端真实路径） ==========

export interface ParcelForecastPayload {
  trackingNo: string
  goodsName?: string
}

export const parcelApi = {
  // ---- 用户端 ----
  /** 包裹预报 POST /user/parcel/forecast */
  forecast: (data: ParcelForecastPayload) => request.post('/user/parcel/forecast', data),

  /** 我的包裹列表 GET /user/parcel/list */
  myList: (params?: object) => request.get('/user/parcel/list', { params }),

  /** 包裹详情 GET /user/parcel/{parcelId} */
  detail: (id: number) => request.get(`/user/parcel/${id}`),

  // ---- 管理员 WMS（对齐 /admin/wms）----
  /** 包裹列表 GET /admin/wms/parcels */
  parcelList: (params?: object) => request.get('/admin/wms/parcels', { params }),
  adminList:  (params?: object) => request.get('/admin/wms/parcels', { params }),

  /** 扫码入库 POST /admin/wms/scan-in */
  scanInbound: (data: { trackingNo: string; shelfNo?: string; isAbnormal?: boolean; abnormalType?: string; abnormalRemark?: string }) =>
    request.post('/admin/wms/scan-in', data),

  /** 称重计费快照 POST /admin/wms/weigh */
  weighAndBill: (data: { orderId: number; actualWeight: number; lengthCm: number; widthCm: number; heightCm: number }) =>
    request.post('/admin/wms/weigh', data),

  /** 分配国际运单（发货出库）POST /admin/wms/assign-shipment */
  assignShipment: (data: { orderId: number; internationalNo?: string; carrier?: string; estimatedArrival?: string }) =>
    request.post('/admin/wms/assign-shipment', data),

  /** 导出面单 GET /admin/wms/label/{orderId} */
  exportLabel: (orderId: number) => request.get(`/admin/wms/label/${orderId}`),

  /** 标记异常（临时通过更新扫码接口实现）*/
  markAbnormal: (data: { parcelId?: number; trackingNo?: string; reason?: string; remark?: string }) =>
    request.post('/admin/wms/scan-in', {
      trackingNo: data.trackingNo || '',
      isAbnormal: true,
      abnormalType: data.reason || 'OTHER',
      abnormalRemark: data.remark,
    }),
}

// ---- 订单 API（对齐后端 /user/order）----
export const orderApi = {
  list: (params?: object) => request.get('/user/order/list', { params }),
  detail: (id: number) => request.get(`/user/order/${id}`),
  create: (data: any) => request.post('/user/order/create', data),
  pay: (orderId: number) => request.post(`/user/order/${orderId}/pay`),
  cancel: (orderId: number) => request.post(`/user/order/${orderId}/cancel`),
  estimateFreight: (channelId: number, parcelId: number) =>
    request.get('/user/order/estimate', { params: { channelId, parcelId } }),

  // 管理员查待发货订单（用 wms parcels 过滤 PACKING 状态）
  pendingShipment: () => request.get('/admin/wms/parcels', { params: { status: 3, size: 50 } }),
  assignShipment: (data: any) => request.post('/admin/wms/assign-shipment', data),
  createHuomcOrder: (orderId: number) => request.post(`/admin/wms/assign-shipment`, { orderId }),
  adminList: (params?: object) => request.get('/admin/wms/parcels', { params }),
}
