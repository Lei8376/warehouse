package com.warehouse.module.adminops.service;

import com.warehouse.module.adminops.dto.StockScope;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.warehouse.module.adminops.dto.AdminCreatePackageRequest;
import com.warehouse.module.adminops.dto.BulkWaybillActionRequest;
import com.warehouse.module.adminops.dto.InboundPackageRequest;
import com.warehouse.module.adminops.dto.ManualPickOrderCreateRequest;
import com.warehouse.module.adminops.dto.OperationLogRequest;
import com.warehouse.module.adminops.dto.OrderPackCompleteRequest;
import com.warehouse.module.adminops.dto.OrderPickAddRequest;
import com.warehouse.module.adminops.dto.OrderPickBatchStatusRequest;
import com.warehouse.module.adminops.dto.OrderPickDeleteRequest;
import com.warehouse.module.adminops.dto.OrderPickScanRequest;
import com.warehouse.module.adminops.dto.OrderPickUpdateRequest;
import com.warehouse.module.adminops.dto.OrderQuoteConfirmRequest;
import com.warehouse.module.adminops.dto.OrderPaymentReceiptRequest;
import com.warehouse.module.adminops.dto.OutboundRequest;
import com.warehouse.module.adminops.dto.PackageOutboundModifyRequest;
import com.warehouse.module.adminops.dto.PackageBatchDeleteRequest;
import com.warehouse.module.adminops.dto.PackageSignRequest;
import com.warehouse.module.adminops.dto.PackageTransferRequest;
import com.warehouse.module.address.entity.ReceiverAddress;
import com.warehouse.module.adminops.dto.StockActionRequest;
import com.warehouse.module.adminops.dto.StockPickRequest;
import com.warehouse.module.order.vo.OrderVO;
import com.warehouse.module.adminops.dto.WarehouseConfigSaveRequest;
import com.warehouse.module.adminops.entity.WarehouseConfig;
import com.warehouse.module.adminops.vo.AdminOrderListVO;
import com.warehouse.module.adminops.vo.AdminPackageVO;
import com.warehouse.module.adminops.vo.AdminWaybillVO;
import com.warehouse.module.adminops.vo.OrderPackDetailVO;
import com.warehouse.module.adminops.vo.OrderPickDetailVO;
import com.warehouse.module.adminops.vo.OrderQuoteDetailVO;
import com.warehouse.module.adminops.vo.StockRemovalRecord;

import java.util.List;
import java.util.Map;
import java.time.LocalDate;

public interface AdminOpsService {

    IPage<AdminWaybillVO> pageWaybills(Integer current, Integer size, Integer status, String keyword);

    Map<String, Long> workCounts(String warehouseCode);
    List<Map<String, Object>> stockCustomers(String prefix, String warehouseCode);
    Map<String, Long> stockCounts(StockScope scope, String warehouseCode, String customerKeyword, String shelfNo,
                                  LocalDate dateFrom, LocalDate dateTo, String trackingNo);

    IPage<AdminPackageVO> pagePackages(Integer current, Integer size, Integer status, boolean outboundOnly, String keyword, String searchType, LocalDate dateFrom, LocalDate dateTo, String trackingNo, Long customerId, String customerKeyword, String warehouseCode, String shelfNo, boolean unclaimed, StockScope scope);

    IPage<StockRemovalRecord> pageStockRemovals(Integer current, Integer size, String trackingNo, String warehouse,
                                              String customer, LocalDate dateFrom, LocalDate dateTo);

    List<ReceiverAddress> stockPickAddresses(Long parcelId);

    OrderVO submitStockPick(StockPickRequest request, Long operatorId, String operatorRole);

    AdminPackageVO locatePackage(String trackingNo);

    List<Map<String, Object>> stockRack(StockScope scope, String warehouseCode, String shelfNo, boolean unclaimed,
                                        String customerKeyword, LocalDate dateFrom, LocalDate dateTo);

    void applyStockAction(StockActionRequest request, Long operatorId, String operatorRole);

    IPage<AdminOrderListVO> pageOrders(Integer current, Integer size, String status, String keyword, Long userId, String customerCode, LocalDate dateFrom, LocalDate dateTo,
            String customerKeyword, String shelfNo, String warehouseCode, String zoneCode, boolean noZone, String position);
    void batchDeleteOrders(List<Long> orderIds, Long operatorId, String operatorRole);
    Long createManualPickOrder(ManualPickOrderCreateRequest request, Long operatorId, String operatorRole);

    Long findPickOrder(String trackingNo);

    OrderPickDetailVO getOrderPickDetail(Long orderId);

    void pickScan(Long orderId, OrderPickScanRequest request, Long operatorId, String operatorRole);
    void addPickItem(Long orderId, OrderPickAddRequest request, Long operatorId, String operatorRole);
    void removePickItems(Long orderId, OrderPickDeleteRequest request, Long operatorId, String operatorRole);
    void updatePickItem(Long orderId, OrderPickUpdateRequest request, Long operatorId, String operatorRole);
    void deletePickOrder(Long orderId, Long operatorId, String operatorRole);
    void batchPickStatus(Long orderId, OrderPickBatchStatusRequest request, Long operatorId, String operatorRole);

    void pickAll(Long orderId, Long operatorId, String operatorRole);

    OrderPackDetailVO getOrderPackDetail(Long orderId);

    void completeOrderPack(Long orderId, OrderPackCompleteRequest request, Long operatorId, String operatorRole);

    OrderQuoteDetailVO getOrderQuoteDetail(Long orderId);

    void recordPaymentReceipt(Long orderId, OrderPaymentReceiptRequest request, Long operatorId, String operatorRole);

    void confirmOrderQuote(Long orderId, OrderQuoteConfirmRequest request, Long operatorId, String operatorRole);

    Map<String, Object> recordDetail(String kind, Long id);

    List<Map<String, Object>> orderLogs(Long orderId);
    Map<String, Object> parcelFlowImages(Long parcelId);
    Map<String, Object> orderFlowImages(Long orderId);

    void signPackage(PackageSignRequest request, Long operatorId, String operatorRole);

    AdminPackageVO createPendingSignPackage(AdminCreatePackageRequest request, Long operatorId, String operatorRole);

    AdminPackageVO createPendingInboundPackage(AdminCreatePackageRequest request, Long operatorId, String operatorRole);

    void confirmSign(Long parcelId, Long operatorId, String operatorRole);

    /** 提交拣货请求（IN_STOCK → PENDING_PICK），可批量 */
    void submitPickRequest(List<Long> parcelIds, List<String> images, String remark, Long operatorId, String operatorRole);

    /** 执行拣货出库（PENDING_PICK/IN_STOCK → PENDING_PACK + 标记已出库） */
    void pickOutbound(Long parcelId, OutboundRequest request, Long operatorId, String operatorRole);

    /** 人工出库（IN_STOCK/PENDING_PICK → OUT_STOCK，不进打包流程） */
    void manualOutbound(Long parcelId, OutboundRequest request, Long operatorId, String operatorRole);

    /** 已出库修正（支持状态回退） */
    void modifyOutboundPackage(Long parcelId, PackageOutboundModifyRequest request, Long operatorId, String operatorRole);
    void batchDeletePackages(PackageBatchDeleteRequest request, Long operatorId, String operatorRole);

    record ScanInboundResult(String outcome, AdminPackageVO parcel, String allocationReason,
                             com.warehouse.module.cancellation.ParcelCancellationService.RestockPreview restock) {
        public ScanInboundResult(String outcome, AdminPackageVO parcel, String allocationReason) {
            this(outcome, parcel, allocationReason, null);
        }
    }

    ScanInboundResult queueInbound(Long id, String warehouseCode, String zoneCode, String rowNo, String shelfNo, Long operatorId, String operatorRole);

    void updatePendingPackages(List<Long> ids, String field, String value, Long operatorId, String operatorRole);

    ScanInboundResult scanInbound(String trackingNo, String warehouseCode, String zoneCode, String rowNo, String shelfNo, Long operatorId, String operatorRole);

    void inboundPackage(InboundPackageRequest request, Long operatorId, String operatorRole);

    void transferPackage(PackageTransferRequest request, Long operatorId, String operatorRole);


    void bulkWaybillAction(BulkWaybillActionRequest request, Long operatorId, String operatorRole);

    String printWaybill(Long parcelId);

    String printMark(Long parcelId);

    List<WarehouseConfig> listWarehouseConfigs();

    WarehouseConfig saveWarehouseConfig(WarehouseConfigSaveRequest request, Long operatorId, String operatorRole);

    void deleteWarehouseConfig(Long id);

    List<Map<String, Object>> listSlotsWithOccupancy(String warehouseCode);

    List<WarehouseConfig> listFreeSlots(String warehouseCode);

    int batchGenerateSlots(Map<String, Object> body, Long operatorId, String operatorRole);

    List<Map<String, Object>> pipelineQueue();

    List<Map<String, Object>> containerOutboundList();

    void writeOperationLog(OperationLogRequest request, Long operatorId, String operatorRole);
}
