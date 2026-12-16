import request from './request'

export interface CustomerDeclarationItem {
  cnName: string
  enName: string
  quantity: string
  unitPrice: string
  declaredUnitPrice: string
  material?: string
  usage?: string
  brand?: string
  hsCode?: string
  batteryDescription?: string
  isBattery: boolean
  isMagnet: boolean
  isLiquid: boolean
  isPowder: boolean
}

export interface CreateOrderPayload {
  parcelIds: number[]
  addressId: number
  channelId: number
  declaration: {
    invoiceCurrencyCode: string
    declaredInvoiceCurrencyCode: string
    parcels: { parcelId: number; items: CustomerDeclarationItem[] }[]
  }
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

  shippingOptions: (country: string) => request.get('/user/order/shipping-options', { params: { country } }),

  wechatPayEnabled: () => request.get('/user/order/wechat-pay-enabled'),
  pay: (orderId: number) => request.post(`/user/order/${orderId}/pay`),
  refreshPayment: (orderId: number) => request.post(`/user/order/${orderId}/pay/refresh`),
  closePayment: (orderId: number) => request.post(`/user/order/${orderId}/pay/close`),

  /** 取消订单 POST /user/order/{orderId}/cancel */

  /** 预估运费 GET /user/order/estimate */
  estimateFreight: (channelId: number, parcelId: number) =>
    request.get('/user/order/estimate', { params: { channelId, parcelId } }),

}
