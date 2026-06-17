package com.warehouse.module.adminops.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.warehouse.module.adminops.dto.AdminCreatePackageRequest;
import com.warehouse.module.adminops.dto.AdminCreatePackOrderRequest;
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
import com.warehouse.module.adminops.dto.OutboundRequest;
import com.warehouse.module.adminops.dto.PackageOutboundModifyRequest;
import com.warehouse.module.adminops.dto.PackageBatchDeleteRequest;
import com.warehouse.module.adminops.dto.PackageReturnRequest;
import com.warehouse.module.adminops.dto.PackageSignRequest;
import com.warehouse.module.adminops.dto.PackageTransferRequest;
import com.warehouse.module.adminops.dto.WarehouseConfigSaveRequest;
import com.warehouse.module.adminops.entity.WarehouseConfig;
import com.warehouse.module.adminops.vo.AdminOrderListVO;
import com.warehouse.module.adminops.vo.AdminPackOrderCreateResultVO;
import com.warehouse.module.adminops.vo.AdminPackageVO;
import com.warehouse.module.adminops.vo.AdminWaybillVO;
import com.warehouse.module.adminops.vo.InStockUserVO;
import com.warehouse.module.adminops.vo.OrderPackDetailVO;
import com.warehouse.module.adminops.vo.OrderPickDetailVO;
import com.warehouse.module.adminops.vo.OrderQuoteDetailVO;

import java.util.List;
import java.util.Map;
import java.time.LocalDate;

public interface AdminOpsService {

    IPage<AdminWaybillVO> pageWaybills(Integer current, Integer size, Integer status, String keyword);

    IPage<AdminPackageVO> pagePackages(Integer current, Integer size, Integer status, boolean outboundOnly, String keyword, String searchType, LocalDate dateFrom, LocalDate dateTo);

    IPage<InStockUserVO> pageInStockUsers(Integer current, Integer size, String keyword, LocalDate dateFrom, LocalDate dateTo);

    List<AdminPackageVO> listUserInStockParcels(Long userId, String keyword, String warehouseCode, LocalDate dateFrom, LocalDate dateTo);

    AdminPackOrderCreateResultVO createAdminPackOrder(AdminCreatePackOrderRequest request, Long operatorId, String operatorRole);

    List<Map<String, Object>> listUserAddresses(Long userId);

    IPage<AdminOrderListVO> pageOrders(Integer current, Integer size, String status, String keyword, Long userId, String customerCode, LocalDate dateFrom, LocalDate dateTo);
    void batchDeleteOrders(List<Long> orderIds, Long operatorId, String operatorRole);
    Long createManualPickOrder(ManualPickOrderCreateRequest request, Long operatorId, String operatorRole);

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

    void confirmOrderQuote(Long orderId, OrderQuoteConfirmRequest request, Long operatorId, String operatorRole);

    List<Map<String, Object>> orderLogs(Long orderId);
    Map<String, Object> parcelFlowImages(Long parcelId);
    Map<String, Object> orderFlowImages(Long orderId);

    void signPackage(PackageSignRequest request, Long operatorId, String operatorRole);

    AdminPackageVO createPendingSignPackage(AdminCreatePackageRequest request, Long operatorId, String operatorRole);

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

    void inboundPackage(InboundPackageRequest request, Long operatorId, String operatorRole);

    void transferPackage(PackageTransferRequest request, Long operatorId, String operatorRole);

    void returnPackage(PackageReturnRequest request, Long operatorId, String operatorRole);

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
