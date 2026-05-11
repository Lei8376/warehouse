import request from './request'

// ========== WMS 仓储作业 API（所有路径对齐后端 /admin/wms） ==========

export const wmsApi = {
  /**
   * 扫码入库
   * POST /admin/wms/scan-in
   * Body: { trackingNo, shelfNo?, isAbnormal?, abnormalType?, abnormalRemark? }
   */
  scanIn: (data: {
    trackingNo: string
    shelfNo?: string
    isAbnormal?: boolean
    abnormalType?: string
    abnormalRemark?: string
  }) => request.post('/admin/wms/scan-in', data),

  /**
   * 称重计费（触发计费快照）
   * POST /admin/wms/weigh
   * Body: { orderId, actualWeight, lengthCm, widthCm, heightCm }
   */
  weigh: (data: {
    orderId: number
    actualWeight: number
    lengthCm: number
    widthCm: number
    heightCm: number
    weightVideoUrl?: string
    photoUrls?: string
  }) => request.post('/admin/wms/weigh', data),

  /**
   * 分配国际干线单号（发货出库）
   * POST /admin/wms/assign-shipment
   * Body: { orderId, internationalNo?, carrier?, estimatedArrival?, trackingUrl?, labelUrl? }
   */
  assignShipment: (data: {
    orderId: number
    internationalNo?: string
    carrier?: string
    estimatedArrival?: string
    trackingUrl?: string
    labelUrl?: string
    customsDocUrl?: string
  }) => request.post('/admin/wms/assign-shipment', data),

  /**
   * 包裹列表（支持状态/关键词筛选）
   * GET /admin/wms/parcels
   */
  parcelList: (params?: {
    current?: number
    size?: number
    status?: number | string
    keyword?: string
  }) => request.get('/admin/wms/parcels', { params }),

  /**
   * 导出面单
   * GET /admin/wms/label/{orderId}
   */
  exportLabel: (orderId: number) => request.get(`/admin/wms/label/${orderId}`),
}

// 同名别名，兼容旧代码
export const parcelList = wmsApi.parcelList
export const weighAndBill = wmsApi.weigh
