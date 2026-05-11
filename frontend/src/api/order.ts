import request from './request'

export interface CreateOrderPayload {
  parcelIds: number[]
  channelId?: number
  receiverName?: string
  receiverPhone?: string
  receiverPassport?: string
  receiverPostCode?: string
  receiverCountry?: string
  receiverProvince?: string
  receiverCity?: string
  receiverAddress?: string
  declaredValue?: number
  remark?: string
  svcRemovePackage?: boolean
  svcReinforce?: boolean
  svcPhoto?: boolean
}

// ========== 订单 API（对齐后端 /user/order） ==========

export const orderApi = {
  /** 我的订单列表 GET /user/order/list */
  list: (params?: object) => request.get('/user/order/list', { params }),

  /** 订单详情 GET /user/order/{orderId} */
  detail: (id: number) => request.get(`/user/order/${id}`),

  /** 提交打包申请（创建订单，初始状态为待拣货） POST /user/order/create */
  create: (data: CreateOrderPayload) => request.post('/user/order/create', data),

  /** 模拟支付 POST /user/order/{orderId}/pay */
  pay: (orderId: number) => request.post(`/user/order/${orderId}/pay`),

  /** 取消订单 POST /user/order/{orderId}/cancel */
  cancel: (orderId: number) => request.post(`/user/order/${orderId}/cancel`),

  /** 预估运费 GET /user/order/estimate */
  estimateFreight: (channelId: number, parcelId: number) =>
    request.get('/user/order/estimate', { params: { channelId, parcelId } }),

  // ---- 管理员操作（对齐 /admin/wms）----
  /** 查待发货（打包中）包裹列表 */
  pendingShipment: () => request.get('/admin/wms/parcels', { params: { status: 2, size: 50 } }),

  /** 分配国际运单（发货）POST /admin/wms/assign-shipment */
  assignShipment: (data: { orderId: number; internationalNo?: string; carrier?: string; estimatedArrival?: string }) =>
    request.post('/admin/wms/assign-shipment', data),

  /** 触发货满舱自动下单（留空 internationalNo，后端自动调用货满舱接口）*/
  createHuomcOrder: (orderId: number) =>
    request.post('/admin/wms/assign-shipment', { orderId }),

  /** 管理员查订单列表（复用包裹列表） */
  adminList: (params?: object) => request.get('/admin/wms/parcels', { params }),
}
