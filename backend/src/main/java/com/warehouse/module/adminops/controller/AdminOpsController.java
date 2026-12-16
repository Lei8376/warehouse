package com.warehouse.module.adminops.controller;

import com.warehouse.module.adminops.dto.StockScope;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.warehouse.common.Result;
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
import com.warehouse.module.adminops.dto.PickRequestDTO;
import com.warehouse.module.adminops.dto.PackageSignRequest;
import com.warehouse.module.adminops.dto.PackageTransferRequest;
import com.warehouse.module.address.entity.ReceiverAddress;
import com.warehouse.module.adminops.dto.StockActionRequest;
import com.warehouse.module.adminops.dto.StockPickRequest;
import com.warehouse.module.order.vo.OrderVO;
import com.warehouse.module.order.service.OrderService;
import com.warehouse.module.adminops.dto.WarehouseConfigSaveRequest;
import com.warehouse.module.adminops.entity.WarehouseConfig;
import com.warehouse.module.adminops.service.AdminOpsService;
import com.warehouse.module.adminops.vo.AdminOrderListVO;
import com.warehouse.module.adminops.vo.AdminPackageVO;
import com.warehouse.module.adminops.vo.AdminWaybillVO;
import com.warehouse.module.adminops.vo.OrderPackDetailVO;
import com.warehouse.module.adminops.vo.OrderPickDetailVO;
import com.warehouse.module.adminops.vo.OrderQuoteDetailVO;
import com.warehouse.module.adminops.vo.StockRemovalRecord;
import com.warehouse.security.SecurityUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Tag(name = "管理员一期操作台")
@RestController
@RequestMapping("/admin/ops")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('MODULE_SHIPPING')")
public class AdminOpsController {

    private final AdminOpsService adminOpsService;
    private final OrderService orderService;

    @GetMapping("/stock/shipping-options")
    public Result<List<OrderService.ShippingOption>> stockShippingOptions(@RequestParam String country) {
        return Result.success(orderService.shippingOptions(country, true));
    }

    @GetMapping("/waybills")
    public Result<IPage<AdminWaybillVO>> waybillList(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword) {
        return Result.success(adminOpsService.pageWaybills(current, size, status, keyword));
    }

    private final com.warehouse.module.cancellation.ParcelCancellationService cancellations;

    @GetMapping("/work-counts")
    public Result<Map<String, Long>> workCounts(@RequestParam(required = false) String warehouseCode) {
        var counts = adminOpsService.workCounts(warehouseCode);
        counts.put("package-return", cancellations.pendingCount(warehouseCode));
        return Result.success(counts);
    }

    @GetMapping("/stock/customers")
    public Result<List<Map<String, Object>>> stockCustomers(@RequestParam String prefix,
            @RequestParam(required = false) String warehouseCode) {
        return Result.success(adminOpsService.stockCustomers(prefix, warehouseCode));
    }

    @GetMapping("/stock/counts")
    public Result<Map<String, Long>> stockCounts(@ModelAttribute StockScope scope,
            @RequestParam(required = false) String warehouseCode,
            @RequestParam(required = false) String customerKeyword,
            @RequestParam(required = false) String shelfNo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(required = false) String trackingNo) {
        return Result.success(adminOpsService.stockCounts(scope, warehouseCode, customerKeyword, shelfNo, dateFrom, dateTo, trackingNo));
    }

    @GetMapping("/packages")
    public Result<IPage<AdminPackageVO>> packageList(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String searchType,
            @RequestParam(required = false) String trackingNo,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) String customerKeyword,
            @RequestParam(required = false) String warehouseCode,
            @RequestParam(required = false) String shelfNo,
            @ModelAttribute StockScope scope,
            @RequestParam(defaultValue = "false") boolean unclaimed,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo) {
        Integer statusInt = null;
        if (status != null && !status.equals("outbound")) {
            try { statusInt = Integer.parseInt(status); } catch (NumberFormatException ignored) {}
        }
        return Result.success(adminOpsService.pagePackages(current, size,
                "outbound".equals(status) ? null : statusInt,
                "outbound".equals(status), keyword, searchType, dateFrom, dateTo, trackingNo, customerId, customerKeyword, warehouseCode, shelfNo, unclaimed, scope));
    }

    @GetMapping("/stock/removals")
    public Result<IPage<StockRemovalRecord>> stockRemovals(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String trackingNo, @RequestParam(required = false) String warehouse,
            @RequestParam(required = false) String customer,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo) {
        return Result.success(adminOpsService.pageStockRemovals(current, size, trackingNo, warehouse, customer, dateFrom, dateTo));
    }

    @GetMapping("/stock/locate")
    public Result<AdminPackageVO> locateStock(@RequestParam String trackingNo) {
        return Result.success(adminOpsService.locatePackage(trackingNo));
    }

    @GetMapping("/stock/rack")
    public Result<List<Map<String, Object>>> stockRack(
            @RequestParam String warehouseCode,
            @RequestParam(required = false) String shelfNo,
            @ModelAttribute StockScope scope,
            @RequestParam(defaultValue = "false") boolean unclaimed,
            @RequestParam(required = false) String customerKeyword,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo) {
        return Result.success(adminOpsService.stockRack(scope, warehouseCode, shelfNo, unclaimed, customerKeyword, dateFrom, dateTo));
    }

    @GetMapping("/stock/{parcelId}/pick-addresses")
    public Result<List<ReceiverAddress>> stockPickAddresses(@PathVariable Long parcelId) {
        return Result.success(adminOpsService.stockPickAddresses(parcelId));
    }

    @PostMapping("/stock/pick")
    public Result<OrderVO> submitStockPick(@Valid @RequestBody StockPickRequest request) {
        return Result.success(adminOpsService.submitStockPick(request, SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole()));
    }

    @PostMapping("/stock/actions")
    public Result<Void> applyStockAction(@Valid @RequestBody StockActionRequest request) {
        adminOpsService.applyStockAction(request, SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole());
        return Result.success();
    }

    @GetMapping("/orders")
    public Result<IPage<AdminOrderListVO>> orderList(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String customerCode,
            @RequestParam(required = false) LocalDate dateFrom,
            @RequestParam(required = false) LocalDate dateTo,
            @RequestParam(required = false) String customerKeyword,
            @RequestParam(required = false) String shelfNo,
            @RequestParam(required = false) String warehouseCode,
            @RequestParam(required = false) String zoneCode,
            @RequestParam(defaultValue = "false") boolean noZone,
            @RequestParam(required = false) String position) {
        return Result.success(adminOpsService.pageOrders(current, size, status, keyword, userId, customerCode, dateFrom, dateTo,
                customerKeyword, shelfNo, warehouseCode, zoneCode, noZone, position));
    }

    @PostMapping("/orders/batch-delete")
    public Result<Void> batchDeleteOrders(@RequestBody Map<String, Object> body) {
        List<Long> ids = ((List<?>) body.getOrDefault("ids", List.of())).stream()
                .map(x -> Long.parseLong(String.valueOf(x))).toList();
        adminOpsService.batchDeleteOrders(ids, SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole());
        return Result.success();
    }

    @PostMapping("/orders/manual-create")
    public Result<Long> manualCreateOrder(@RequestBody ManualPickOrderCreateRequest request) {
        return Result.success(adminOpsService.createManualPickOrder(request, SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole()));
    }

    @GetMapping("/orders/{id}/pick-detail")
    public Result<OrderPickDetailVO> orderPickDetail(@PathVariable Long id) {
        return Result.success(adminOpsService.getOrderPickDetail(id));
    }

    @GetMapping("/orders/pick/lookup")
    public Result<Long> findPickOrder(@RequestParam String trackingNo) {
        if (!org.springframework.util.StringUtils.hasText(trackingNo) || trackingNo.length() > 64) {
            throw new com.warehouse.common.BusinessException("请输入有效的快递单号");
        }
        return Result.success(adminOpsService.findPickOrder(trackingNo));
    }

    @PostMapping("/orders/{id}/pick/scan")
    public Result<Void> orderPickScan(@PathVariable Long id, @Valid @RequestBody OrderPickScanRequest request) {
        adminOpsService.pickScan(id, request, SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole());
        return Result.success();
    }

    @PostMapping("/orders/{id}/pick/add")
    public Result<Void> orderPickAdd(@PathVariable Long id, @Valid @RequestBody OrderPickAddRequest request) {
        adminOpsService.addPickItem(id, request, SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole());
        return Result.success();
    }

    @PostMapping("/orders/{id}/pick/remove")
    public Result<Void> orderPickRemove(@PathVariable Long id, @RequestBody OrderPickDeleteRequest request) {
        adminOpsService.removePickItems(id, request, SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole());
        return Result.success();
    }

    @PostMapping("/orders/{id}/pick/update")
    public Result<Void> orderPickUpdate(@PathVariable Long id, @RequestBody OrderPickUpdateRequest request) {
        adminOpsService.updatePickItem(id, request, SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole());
        return Result.success();
    }

    @PostMapping("/orders/{id}/pick/batch-status")
    public Result<Void> orderPickBatchStatus(@PathVariable Long id, @RequestBody OrderPickBatchStatusRequest request) {
        adminOpsService.batchPickStatus(id, request, SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole());
        return Result.success();
    }

    @DeleteMapping("/orders/{id}/pick-order")
    public Result<Void> orderPickDeleteOrder(@PathVariable Long id) {
        adminOpsService.deletePickOrder(id, SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole());
        return Result.success();
    }

    @PostMapping("/orders/{id}/pick/all")
    public Result<Void> orderPickAll(@PathVariable Long id) {
        adminOpsService.pickAll(id, SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole());
        return Result.success();
    }

    @GetMapping("/orders/{id}/pack-detail")
    public Result<OrderPackDetailVO> orderPackDetail(@PathVariable Long id) {
        return Result.success(adminOpsService.getOrderPackDetail(id));
    }

    @PostMapping("/orders/{id}/pack/complete")
    public Result<Void> orderPackComplete(@PathVariable Long id, @RequestBody OrderPackCompleteRequest request) {
        adminOpsService.completeOrderPack(id, request, SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole());
        return Result.success();
    }

    @GetMapping("/orders/{id}/quote-detail")
    public Result<OrderQuoteDetailVO> orderQuoteDetail(@PathVariable Long id) {
        return Result.success(adminOpsService.getOrderQuoteDetail(id));
    }

    @PostMapping("/orders/{id}/quote/confirm")
    public Result<Void> orderQuoteConfirm(@PathVariable Long id, @RequestBody OrderQuoteConfirmRequest request) {
        adminOpsService.confirmOrderQuote(id, request, SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole());
        return Result.success();
    }

    @PostMapping("/orders/{id}/payment/receipt")
    public Result<Void> recordPaymentReceipt(@PathVariable Long id, @Valid @RequestBody OrderPaymentReceiptRequest request) {
        adminOpsService.recordPaymentReceipt(id, request, SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole());
        return Result.success();
    }

    private final org.springframework.jdbc.core.JdbcTemplate historyJdbc;

    @GetMapping("/records/{kind:parcel|order}/{id}")
    public Result<Map<String, Object>> recordDetail(@PathVariable String kind, @PathVariable Long id) {
        return Result.success(adminOpsService.recordDetail(kind, id));
    }

    @GetMapping("/records/{kind:parcel|order}/{id}/history")
    public Result<List<Map<String, Object>>> recordHistory(@PathVariable String kind, @PathVariable Long id,
            @RequestParam(defaultValue = "0") int offset) {
        String events = "parcel".equals(kind) ? """
                SELECT '入库' description, in_time event_time FROM parcel WHERE id=?
                UNION SELECT '入库', l.created_at FROM package_logs l
                  WHERE parcel_id=? AND operation_type IN ('PACKAGE_INBOUND','FIRST_INBOUND_SNAPSHOT','RETURN_RESTOCK')
                  AND NOT EXISTS (SELECT 1 FROM parcel p WHERE p.id=parcel_id AND ABS(TIMESTAMPDIFF(SECOND,p.in_time,l.created_at)) < 2)
                UNION SELECT '下架出库', outbound_time FROM parcel WHERE id=?
                UNION SELECT '扫码出库', b.dispatched_at FROM pack_order_item i
                  JOIN pack_order_box b ON i.order_id=b.order_id AND (i.packed_box_id=b.id OR
                    (i.packed_box_id IS NULL AND (SELECT COUNT(*) FROM pack_order_box x WHERE x.order_id=i.order_id)=1))
                  WHERE i.parcel_id=?
                UNION SELECT '退货寄出', created_at FROM package_logs WHERE parcel_id=? AND operation_type='RETURN_SHIP'
                """ : """
                SELECT '打包完成' description, pack_time event_time FROM pack_order WHERE id=?
                UNION SELECT '确认报价', COALESCE(quote_time,quoted_at) FROM pack_order WHERE id=?
                UNION SELECT '付款到账', pay_time FROM pack_order WHERE id=?
                UNION SELECT '运单生成', MIN(created_at) FROM order_logs WHERE order_id=? AND operation_type='WAYBILL_READY'
                UNION SELECT '运单建档', MIN(created_at) FROM shipment s WHERE order_id=?
                  AND COALESCE(NULLIF(international_no,''),NULLIF(channel_waybill_no,''),NULLIF(provider_waybill_no,''),NULLIF(huomc_waybill_no,'')) IS NOT NULL
                  AND NOT EXISTS (SELECT 1 FROM order_logs l WHERE l.order_id=s.order_id AND l.operation_type='WAYBILL_READY')
                """;
        String table = "parcel".equals(kind) ? "parcel" : "pack_order";
        String sql = """
                SELECT description, DATE_FORMAT(event_time,'%%Y-%%m-%%dT%%H:%%i:%%s') AS createdAt
                FROM (%s) events WHERE event_time IS NOT NULL
                  AND EXISTS (SELECT 1 FROM %s WHERE id=? AND deleted=0)
                ORDER BY event_time DESC, description LIMIT 11 OFFSET ?
                """.formatted(events, table);
        return Result.success(historyJdbc.queryForList(sql, id,id,id,id,id,id, Math.max(0, offset)));
    }

    @GetMapping("/orders/{id}/logs")
    public Result<List<Map<String, Object>>> orderLogs(@PathVariable Long id) {
        return Result.success(adminOpsService.orderLogs(id));
    }

    @GetMapping("/images/parcel/{parcelId}")
    public Result<Map<String, Object>> parcelFlowImages(@PathVariable Long parcelId) {
        return Result.success(adminOpsService.parcelFlowImages(parcelId));
    }

    @GetMapping("/images/order/{orderId}")
    public Result<Map<String, Object>> orderFlowImages(@PathVariable Long orderId) {
        return Result.success(adminOpsService.orderFlowImages(orderId));
    }

    @PostMapping("/packages/sign")
    public Result<Void> signPackage(@Valid @RequestBody PackageSignRequest request) {
        adminOpsService.signPackage(request, SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole());
        return Result.success();
    }

    @PostMapping("/packages/create")
    public Result<AdminPackageVO> createPendingSign(@Valid @RequestBody AdminCreatePackageRequest request) {
        return Result.success(adminOpsService.createPendingSignPackage(request,
                SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole()));
    }

    @PostMapping("/packages/create-inbound")
    public Result<AdminPackageVO> createPendingInbound(@Valid @RequestBody AdminCreatePackageRequest request) {
        return Result.success(adminOpsService.createPendingInboundPackage(request,
                SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole()));
    }

    @PostMapping("/packages/{id}/confirm-sign")
    public Result<Void> confirmSign(@PathVariable Long id) {
        adminOpsService.confirmSign(id, SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole());
        return Result.success();
    }

    /** 提交拣货请求（批量：IN_STOCK → PENDING_PICK） */
    @PostMapping("/packages/pick-request")
    public Result<Void> submitPickRequest(@RequestBody PickRequestDTO req) {
        adminOpsService.submitPickRequest(req.getParcelIds(), req.getImages(), req.getRemark(),
                SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole());
        return Result.success();
    }

    /** 拣货出库（PENDING_PICK/IN_STOCK → PENDING_PACK） */
    @PostMapping("/packages/{id}/pick-outbound")
    public Result<Void> pickOutbound(@PathVariable Long id, @RequestBody OutboundRequest req) {
        adminOpsService.pickOutbound(id, req, SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole());
        return Result.success();
    }

    /** 人工出库（IN_STOCK/PENDING_PICK → OUT_STOCK） */
    @PostMapping("/packages/{id}/manual-outbound")
    public Result<Void> manualOutbound(@PathVariable Long id, @RequestBody OutboundRequest req) {
        adminOpsService.manualOutbound(id, req, SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole());
        return Result.success();
    }

    @PostMapping("/packages/{id}/modify-outbound")
    public Result<Void> modifyOutbound(@PathVariable Long id, @RequestBody PackageOutboundModifyRequest req) {
        adminOpsService.modifyOutboundPackage(id, req, SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole());
        return Result.success();
    }

    @PostMapping("/packages/batch-delete")
    public Result<Void> batchDeletePackages(@Valid @RequestBody PackageBatchDeleteRequest request) {
        adminOpsService.batchDeletePackages(request, SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole());
        return Result.success();
    }

    public record ScanInboundRequest(
            @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max = 64) String trackingNo,
            @jakarta.validation.constraints.Size(max = 32) String warehouseCode,
            @jakarta.validation.constraints.Size(max = 32) String shelfNo,
            @jakarta.validation.constraints.Size(max = 32) String zoneCode,
            @jakarta.validation.constraints.Size(max = 32) String rowNo) {}

    public record QueueInboundRequest(
            @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max = 32) String warehouseCode,
            @jakarta.validation.constraints.Size(max = 32) String zoneCode,
            @jakarta.validation.constraints.Size(max = 32) String rowNo,
            @jakarta.validation.constraints.Size(max = 32) String shelfNo) {}

    @PostMapping("/packages/{id}/queue-inbound")
    public Result<AdminOpsService.ScanInboundResult> queueInbound(@PathVariable Long id,
                                                                   @Valid @RequestBody QueueInboundRequest request) {
        return Result.success(adminOpsService.queueInbound(id, request.warehouseCode(), request.zoneCode(), request.rowNo(), request.shelfNo(),
                SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole()));
    }

    public record PendingPackageUpdate(
            @jakarta.validation.constraints.NotEmpty @jakarta.validation.constraints.Size(max = 100)
            List<@jakarta.validation.constraints.NotNull Long> ids,
            @jakarta.validation.constraints.NotBlank String field,
            @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max = 255) String value) {}

    @PutMapping("/packages/pending-batch")
    public Result<Void> updatePendingPackages(@Valid @RequestBody PendingPackageUpdate request) {
        adminOpsService.updatePendingPackages(request.ids(), request.field(), request.value().strip(),
                SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole());
        return Result.success();
    }

    public record ScanRestockRequest(
            @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max = 64) String trackingNo,
            @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max = 32) String warehouseCode,
            @jakarta.validation.constraints.Size(max = 32) String zoneCode,
            @jakarta.validation.constraints.Size(max = 32) String rowNo,
            @jakarta.validation.constraints.Size(max = 32) String shelfNo) {}

    @PostMapping("/packages/scan-restock/{id}")
    public Result<String> scanRestock(@PathVariable Long id, @Valid @RequestBody ScanRestockRequest request) {
        return Result.success(cancellations.confirmRestock(id, SecurityUtil.getCurrentUserId(),
                request.trackingNo(), request.warehouseCode(), request.zoneCode(), request.rowNo(), request.shelfNo()));
    }

    @PostMapping("/packages/scan-inbound")
    public Result<AdminOpsService.ScanInboundResult> scanInbound(@Valid @RequestBody ScanInboundRequest request) {
        var restock = cancellations.previewRestock(request.trackingNo());
        if (restock != null) {
            return Result.success(new AdminOpsService.ScanInboundResult("CONFIRM_RESTOCK", null, null, restock));
        }
        return Result.success(adminOpsService.scanInbound(request.trackingNo(), request.warehouseCode(), request.zoneCode(), request.rowNo(), request.shelfNo(),
                SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole()));
    }

    @PostMapping("/packages/{id}/inbound")
    public Result<Void> inboundPackage(@PathVariable Long id, @Valid @RequestBody InboundPackageRequest request) {
        request.setParcelId(id);
        adminOpsService.inboundPackage(request, SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole());
        return Result.success();
    }

    @PostMapping("/packages/transfer")
    public Result<Void> transferPackage(@Valid @RequestBody PackageTransferRequest request) {
        adminOpsService.transferPackage(request, SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole());
        return Result.success();
    }


    @PostMapping("/waybills/bulk")
    public Result<Void> bulkWaybills(@Valid @RequestBody BulkWaybillActionRequest request) {
        adminOpsService.bulkWaybillAction(request, SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole());
        return Result.success();
    }

    @GetMapping("/waybills/{parcelId}/print")
    public Result<String> printWaybill(@PathVariable Long parcelId) {
        return Result.success(adminOpsService.printWaybill(parcelId));
    }

    @GetMapping("/waybills/{parcelId}/mark")
    public Result<String> printMark(@PathVariable Long parcelId) {
        return Result.success(adminOpsService.printMark(parcelId));
    }

    @GetMapping("/warehouse-config")
    public Result<List<WarehouseConfig>> warehouseConfigList() {
        return Result.success(adminOpsService.listWarehouseConfigs());
    }

    /** 带库位占用情况的查询（返回每个库位当前存放的包裹信息） */
    @GetMapping("/warehouse-config/slots")
    public Result<List<Map<String, Object>>> warehouseSlots(
            @RequestParam(required = false) String warehouseCode) {
        return Result.success(adminOpsService.listSlotsWithOccupancy(warehouseCode));
    }

    /** 仅返回空闲库位（用于入库时选择） */
    @GetMapping("/warehouse-config/free-slots")
    public Result<List<WarehouseConfig>> freeSlots(
            @RequestParam(required = false) String warehouseCode) {
        return Result.success(adminOpsService.listFreeSlots(warehouseCode));
    }

    @PostMapping("/warehouse-config")
    public Result<WarehouseConfig> saveWarehouseConfig(@RequestBody WarehouseConfigSaveRequest request) {
        return Result.success(adminOpsService.saveWarehouseConfig(request,
                SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole()));
    }

    @DeleteMapping("/warehouse-config/{id}")
    public Result<Void> deleteWarehouseConfig(@PathVariable Long id) {
        adminOpsService.deleteWarehouseConfig(id);
        return Result.success();
    }

    /** 批量生成库位（按排×层×位自动生成） */
    @PostMapping("/warehouse-config/batch-generate")
    public Result<Integer> batchGenerateSlots(@RequestBody Map<String, Object> body) {
        return Result.success(adminOpsService.batchGenerateSlots(body,
                SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole()));
    }

    @GetMapping("/pipeline")
    public Result<List<Map<String, Object>>> pipelineQueue() {
        return Result.success(adminOpsService.pipelineQueue());
    }

    @GetMapping("/container-outbound")
    public Result<List<Map<String, Object>>> containerOutboundList() {
        return Result.success(adminOpsService.containerOutboundList());
    }

    @PostMapping("/logs")
    public Result<Void> writeOperationLog(@RequestBody OperationLogRequest request) {
        String targetType = request.getTargetType();
        if (targetType == null || !List.of("ORDER", "PACKAGE", "PARCEL", "WAYBILL", "BULK").contains(targetType)) {
            throw new org.springframework.security.access.AccessDeniedException("该日志类型由后端记录");
        }
        adminOpsService.writeOperationLog(request, SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole());
        return Result.success();
    }
}
