import type { CreateOrderPayload } from './order'
import request from './request'
import type { AddressPayload } from './address'

export interface AdminOpsQuery {
  current?: number
  size?: number
  trackingNo?: string
  customerId?: number
  searchType?: string
  keyword?: string
  status?: string | number
  userId?: number
  customerCode?: string
  dateFrom?: string
  dateTo?: string
  customerKeyword?: string
  shelfNo?: string
  unclaimed?: boolean
  issues?: boolean
  selectedCustomer?: number
  zoneCode?: string
  noZone?: boolean
  position?: string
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

interface PackageRegistration {
  userId: number
  trackingNo?: string
  goodsName?: string
  carrier?: string
  remark?: string
}

export interface StockAction {
  action: 'REMOVE' | 'MOVE' | 'ASSIGN' | 'EDIT' | 'UPDATE_DETAILS'
  packages: { id: number; slotId?: number }[]
  customerId?: number
  goodsName?: string
  internalRemark?: string
  inTime?: string
  reason?: string
  abnormalType?: string
  abnormalDescription?: string
}

export const adminOpsApi = {
  packageSignSetting: () => request.get<unknown, { data: { enabled: boolean } }>('/admin/ops/config/package-sign'),
  updatePackageSignSetting: (enabled: boolean) =>
    request.put<unknown, { data: { enabled: boolean } }>('/admin/ops/config/package-sign', { enabled }),
  waybillList: (params?: AdminOpsQuery) => request.get('/admin/ops/waybills', { params }),
  workCounts: (warehouseCode?: string) => request.get('/admin/ops/work-counts', { params: { warehouseCode } }),
  stockCounts: (params: AdminOpsQuery) => request.get('/admin/ops/stock/counts', { params }),
  stockCustomers: (prefix: string, warehouseCode?: string) => request.get('/admin/ops/stock/customers', { params: { prefix, warehouseCode } }),
  packageList: (params?: AdminOpsQuery) => request.get('/admin/ops/packages', { params }),
  stockRemovals: (params: Pick<AdminOpsQuery, 'current' | 'size' | 'trackingNo' | 'dateFrom' | 'dateTo'> & { warehouse?: string; customer?: string }) =>
    request.get('/admin/ops/stock/removals', { params }),
  locateStock: (trackingNo: string) => request.get('/admin/ops/stock/locate', { params: { trackingNo } }),
  stockRack: (params: AdminOpsQuery & { warehouseCode: string }) => request.get('/admin/ops/stock/rack', { params }),
  stockPickAddresses: (parcelId: number) =>
    request.get<unknown, { data: unknown[] }>(`/admin/ops/stock/${parcelId}/pick-addresses`),
  stockShippingOptions: (country: string) => request.get('/admin/ops/stock/shipping-options', { params: { country } }),
  submitStockPick: (data: Pick<CreateOrderPayload, 'parcelIds' | 'channelId' | 'declaration'> & { customerId: number } & ({ addressId: number } | { newAddress: AddressPayload })) =>
    request.post<unknown, { data: { id: number; orderNo: string } }>('/admin/ops/stock/pick', data),
  applyStockAction: (data: StockAction) => request.post('/admin/ops/stock/actions', data),
  orderList: (params?: AdminOpsQuery) => request.get('/admin/ops/orders', { params }),
  orderBatchDelete: (data: { ids: number[] }) => request.post('/admin/ops/orders/batch-delete', data),
  findPickOrder: (trackingNo: string) => request.get('/admin/ops/orders/pick/lookup', { params: { trackingNo } }),
  orderPickDetail: (id: number) => request.get(`/admin/ops/orders/${id}/pick-detail`),
  orderManualCreate: (data: Record<string, unknown>) => request.post('/admin/ops/orders/manual-create', data),
  orderPickScan: (id: number, data: { trackingNo: string; pickWeight?: number; images?: string[]; cameraImages?: string[]; remark?: string }) => request.post(`/admin/ops/orders/${id}/pick/scan`, data),
  orderPickAdd: (id: number, data: { trackingNo: string }) => request.post(`/admin/ops/orders/${id}/pick/add`, data),
  orderPickRemove: (id: number, data: { itemIds: number[] }) => request.post(`/admin/ops/orders/${id}/pick/remove`, data),
  orderPickUpdate: (id: number, data: Record<string, unknown>) => request.post(`/admin/ops/orders/${id}/pick/update`, data),
  orderPickBatchStatus: (id: number, data: { itemIds: number[]; pickStatus: number }) => request.post(`/admin/ops/orders/${id}/pick/batch-status`, data),
  orderPickDeleteOrder: (id: number) => request.delete(`/admin/ops/orders/${id}/pick-order`),
  orderPickAll: (id: number) => request.post(`/admin/ops/orders/${id}/pick/all`),
  orderPackDetail: (id: number) => request.get(`/admin/ops/orders/${id}/pack-detail`),
  orderPackComplete: (id: number, data: Record<string, unknown>) => request.post(
    `/admin/ops/orders/${id}/pack/complete`, data, { timeout: 180_000 },
  ),
  orderQuoteDetail: (id: number) => request.get(`/admin/ops/orders/${id}/quote-detail`),
  orderQuoteConfirm: (id: number, data: Record<string, unknown>) => request.post(`/admin/ops/orders/${id}/quote/confirm`, data),
  recordPaymentReceipt: (id: number, data: { amount: string; reference: string }) =>
    request.post(`/admin/ops/orders/${id}/payment/receipt`, data),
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

  createPendingSign: (data: PackageRegistration) =>
    request.post('/admin/ops/packages/create', data),
  createPendingInbound: (data: PackageRegistration) =>
    request.post('/admin/ops/packages/create-inbound', data),

  confirmSign: (id: number) =>
    request.post(`/admin/ops/packages/${id}/confirm-sign`),

  queueInbound: (id: number, warehouseCode: string, scope?: { zoneCode?: string; rowNo?: string; shelfNo?: string }) =>
    request.post(`/admin/ops/packages/${id}/queue-inbound`, { warehouseCode, ...scope }),
  updatePendingPackages: (data: { ids: number[]; field: 'goodsName' | 'internalRemark'; value: string }) =>
    request.put('/admin/ops/packages/pending-batch', data),

  scanInbound: (data: { trackingNo: string; warehouseCode?: string; shelfNo?: string; zoneCode?: string; rowNo?: string }) =>
    request.post('/admin/ops/packages/scan-inbound', data),

  scanRestock: (id: number, data: { trackingNo: string; warehouseCode: string; zoneCode?: string; rowNo?: string; shelfNo?: string }) =>
    request.post('/admin/ops/packages/scan-restock/' + id, data),

  inboundPackage: (id: number, data: {
    warehouseCode?: string; zoneCode?: string; shelfNo?: string; userId?: number;
    goodsType?: string; weight?: number; length?: number; width?: number; height?: number;
    inboundRemark?: string; preReportRemark?: string; isPrint?: boolean; deliveryMode?: string;
    photos?: string[];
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


  bulkUpdateWaybills: (data: { ids: number[]; action: string; payload?: Record<string, unknown> }) =>
    request.post('/admin/ops/waybills/bulk', data),
  batchDeletePackages: (data: { ids: number[]; reason?: string; force?: boolean; pendingOnly?: boolean; stockOnly?: boolean }) =>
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

  zones: (code: string) => request.get('/admin/warehouse/' + encodeURIComponent(code) + '/zones'),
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
