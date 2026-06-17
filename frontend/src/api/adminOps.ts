import request from './request'

export interface AdminOpsQuery {
  current?: number
  size?: number
  searchType?: string
  keyword?: string
  status?: string | number
  userId?: number
  customerCode?: string
  dateFrom?: string
  dateTo?: string
  customerKeyword?: string
  warehouseCode?: string
  channelCode?: string
}

export interface OperationLogPayload {
  operationType: string
  targetType: string
  targetId?: number | string
  targetNo?: string
  description?: string
  extra?: Record<string, unknown>
}

export const adminOpsApi = {
  waybillList: (params?: AdminOpsQuery) => request.get('/admin/ops/waybills', { params }),
  packageList: (params?: AdminOpsQuery) => request.get('/admin/ops/packages', { params }),
  inStockUsers: (params?: AdminOpsQuery) => request.get('/admin/ops/packages/in-stock-users', { params }),
  userInStockParcels: (userId: number, params?: Pick<AdminOpsQuery, 'keyword' | 'warehouseCode' | 'dateFrom' | 'dateTo'>) =>
    request.get(`/admin/ops/users/${userId}/in-stock-parcels`, { params }),
  userAddresses: (userId: number) => request.get(`/admin/ops/users/${userId}/addresses`),
  createPackOrder: (data: { userId: number; parcelIds: number[]; addressId?: number; routeId?: number; remark?: string }) =>
    request.post('/admin/ops/pack-orders', data),
  orderList: (params?: AdminOpsQuery) => request.get('/admin/ops/orders', { params }),
  orderBatchDelete: (data: { ids: number[] }) => request.post('/admin/ops/orders/batch-delete', data),
  orderPickDetail: (id: number) => request.get(`/admin/ops/orders/${id}/pick-detail`),
  orderManualCreate: (data: Record<string, unknown>) => request.post('/admin/ops/orders/manual-create', data),
  orderPickScan: (id: number, data: { trackingNo: string; images?: string[]; cameraImages?: string[]; remark?: string }) => request.post(`/admin/ops/orders/${id}/pick/scan`, data),
  orderPickAdd: (id: number, data: { trackingNo: string }) => request.post(`/admin/ops/orders/${id}/pick/add`, data),
  orderPickRemove: (id: number, data: { itemIds: number[] }) => request.post(`/admin/ops/orders/${id}/pick/remove`, data),
  orderPickUpdate: (id: number, data: Record<string, unknown>) => request.post(`/admin/ops/orders/${id}/pick/update`, data),
  orderPickBatchStatus: (id: number, data: { itemIds: number[]; pickStatus: number }) => request.post(`/admin/ops/orders/${id}/pick/batch-status`, data),
  orderPickDeleteOrder: (id: number) => request.delete(`/admin/ops/orders/${id}/pick-order`),
  orderPickAll: (id: number) => request.post(`/admin/ops/orders/${id}/pick/all`),
  orderPackDetail: (id: number) => request.get(`/admin/ops/orders/${id}/pack-detail`),
  orderPackComplete: (id: number, data: Record<string, unknown>) => request.post(`/admin/ops/orders/${id}/pack/complete`, data),
  orderQuoteDetail: (id: number) => request.get(`/admin/ops/orders/${id}/quote-detail`),
  orderQuoteConfirm: (id: number, data: Record<string, unknown>) => request.post(`/admin/ops/orders/${id}/quote/confirm`, data),
  orderLogs: (id: number) => request.get(`/admin/ops/orders/${id}/logs`),
  parcelFlowImages: (parcelId: number) => request.get(`/admin/ops/images/parcel/${parcelId}`),
  orderFlowImages: (orderId: number) => request.get(`/admin/ops/images/order/${orderId}`),
  configOptions: () => request.get('/admin/ops/config/options'),
  routeEstimate: (id: number, params: { actualWeight?: number; lengthCm?: number; widthCm?: number; heightCm?: number }) =>
    request.get(`/admin/ops/config/shipping-routes/${id}/estimate`, { params }),
  boxSpecList: (params?: { keyword?: string }) => request.get('/admin/ops/config/box-specs', { params }),
  saveBoxSpec: (data: Record<string, unknown>) => request.post('/admin/ops/config/box-specs', data),
  toggleBoxSpec: (id: number, enabled: number) => request.post(`/admin/ops/config/box-specs/${id}/toggle`, null, { params: { enabled } }),
  deleteBoxSpec: (id: number) => request.delete(`/admin/ops/config/box-specs/${id}`),
  shippingRouteList: (params?: { keyword?: string }) => request.get('/admin/ops/config/shipping-routes', { params }),
  saveShippingRoute: (data: Record<string, unknown>) => request.post('/admin/ops/config/shipping-routes', data),
  toggleShippingRoute: (id: number, enabled: number) => request.post(`/admin/ops/config/shipping-routes/${id}/toggle`, null, { params: { enabled } }),
  deleteShippingRoute: (id: number) => request.delete(`/admin/ops/config/shipping-routes/${id}`),
  packServiceFeeList: (params?: { keyword?: string }) => request.get('/admin/ops/config/pack-service-fees', { params }),
  savePackServiceFee: (data: Record<string, unknown>) => request.post('/admin/ops/config/pack-service-fees', data),
  togglePackServiceFee: (id: number, enabled: number) => request.post(`/admin/ops/config/pack-service-fees/${id}/toggle`, null, { params: { enabled } }),
  deletePackServiceFee: (id: number) => request.delete(`/admin/ops/config/pack-service-fees/${id}`),
  insuranceConfigList: (params?: { keyword?: string }) => request.get('/admin/ops/config/insurance-configs', { params }),
  saveInsuranceConfig: (data: Record<string, unknown>) => request.post('/admin/ops/config/insurance-configs', data),
  toggleInsuranceConfig: (id: number, enabled: number) => request.post(`/admin/ops/config/insurance-configs/${id}/toggle`, null, { params: { enabled } }),
  deleteInsuranceConfig: (id: number) => request.delete(`/admin/ops/config/insurance-configs/${id}`),

  signParcel: (data: { trackingNo: string; warehouseCode?: string; signedAt?: string }) =>
    request.post('/admin/ops/packages/sign', data),

  createPendingSign: (data: { userId: number; trackingNo?: string; goodsName?: string; carrier?: string; remark?: string }) =>
    request.post('/admin/ops/packages/create', data),

  confirmSign: (id: number) =>
    request.post(`/admin/ops/packages/${id}/confirm-sign`),

  inboundPackage: (id: number, data: {
    warehouseCode?: string; zoneCode?: string; shelfNo?: string; userId?: number;
    goodsType?: string; weight?: number; length?: number; width?: number; height?: number;
    inboundRemark?: string; preReportRemark?: string; isPrint?: boolean; deliveryMode?: string;
    forceOccupy?: boolean; photos?: string[];
  }) => request.post(`/admin/ops/packages/${id}/inbound`, data),

  // 拣货 & 出库
  submitPickRequest: (data: { parcelIds: number[]; images?: string[]; remark?: string }) =>
    request.post('/admin/ops/packages/pick-request', data),
  pickOutbound: (id: number, data: { images?: string[]; remark?: string }) =>
    request.post(`/admin/ops/packages/${id}/pick-outbound`, data),
  manualOutbound: (id: number, data: { images?: string[]; remark?: string }) =>
    request.post(`/admin/ops/packages/${id}/manual-outbound`, data),
  modifyOutbound: (id: number, data: {
    status?: number
    shelfNo?: string
    outboundType?: string
    outboundImages?: string[]
    outboundRemark?: string
    reason?: string
  }) => request.post(`/admin/ops/packages/${id}/modify-outbound`, data),

  transferPackage: (data: { parcelId: number; newUserId?: number; newCustomerCode?: string; reason?: string }) =>
    request.post('/admin/ops/packages/transfer', data),

  returnPackage: (data: { parcelId: number; reservationNo?: string; returnAddress?: string; remark?: string }) =>
    request.post('/admin/ops/packages/return', data),

  bulkUpdateWaybills: (data: { ids: number[]; action: string; payload?: Record<string, unknown> }) =>
    request.post('/admin/ops/waybills/bulk', data),
  batchDeletePackages: (data: { ids: number[]; reason?: string; force?: boolean }) =>
    request.post('/admin/ops/packages/batch-delete', data),

  printWaybill: (id: number) => request.get(`/admin/ops/waybills/${id}/print`),
  printMark: (id: number) => request.get(`/admin/ops/waybills/${id}/mark`),

  warehouseConfigList: () => request.get('/admin/ops/warehouse-config'),
  warehouseSlots: (warehouseCode?: string) =>
    request.get('/admin/ops/warehouse-config/slots', { params: warehouseCode ? { warehouseCode } : {} }),
  freeSlots: (warehouseCode?: string) =>
    request.get('/admin/ops/warehouse-config/free-slots', { params: warehouseCode ? { warehouseCode } : {} }),
  saveWarehouseConfig: (data: Record<string, unknown>) => request.post('/admin/ops/warehouse-config', data),
  deleteWarehouseConfig: (id: number) => request.delete(`/admin/ops/warehouse-config/${id}`),
  batchGenerateSlots: (data: Record<string, unknown>) => request.post('/admin/ops/warehouse-config/batch-generate', data),

  pipelineQueue: (params?: AdminOpsQuery) => request.get('/admin/ops/pipeline', { params }),
  containerOutboundList: (params?: AdminOpsQuery) => request.get('/admin/ops/container-outbound', { params }),

  writeOperationLog: (data: OperationLogPayload) => request.post('/admin/ops/logs', data),
}

// ===== 仓库管理 API =====
export const warehouseApi = {
  // 仓库
  list: (params?: { keyword?: string; status?: number }) =>
    request.get('/admin/warehouse', { params }),
  save: (data: Record<string, unknown>) =>
    request.post('/admin/warehouse', data),
  delete: (id: number) =>
    request.delete(`/admin/warehouse/${id}`),
  toggleStatus: (id: number, status: number) =>
    request.patch(`/admin/warehouse/${id}/status`, { status }),

  // 库位
  slots: (warehouseCode: string) =>
    request.get(`/admin/warehouse/${warehouseCode}/slots`),
  freeSlots: (warehouseCode: string) =>
    request.get(`/admin/warehouse/${warehouseCode}/free-slots`),
  saveSlot: (warehouseCode: string, data: Record<string, unknown>) =>
    request.post(`/admin/warehouse/${warehouseCode}/slots`, data),
  deleteSlot: (slotId: number) =>
    request.delete(`/admin/warehouse/slots/${slotId}`),
  batchSlots: (data: { ids: number[]; delete?: boolean; status?: number }) =>
    request.post('/admin/warehouse/slots/batch', data),
  batchGenerateSlots: (warehouseCode: string, data: Record<string, unknown>) =>
    request.post(`/admin/warehouse/${warehouseCode}/slots/batch-generate`, data),
}
