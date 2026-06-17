package com.warehouse.module.adminops.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.warehouse.common.Result;
import com.warehouse.module.adminops.dto.AdminCreatePackOrderRequest;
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
import com.warehouse.module.adminops.dto.OutboundRequest;
import com.warehouse.module.adminops.dto.PackageOutboundModifyRequest;
import com.warehouse.module.adminops.dto.PackageBatchDeleteRequest;
import com.warehouse.module.adminops.dto.PickRequestDTO;
import com.warehouse.module.adminops.dto.PackageReturnRequest;
import com.warehouse.module.adminops.dto.PackageSignRequest;
import com.warehouse.module.adminops.dto.PackageTransferRequest;
import com.warehouse.module.adminops.dto.WarehouseConfigSaveRequest;
import com.warehouse.module.adminops.entity.WarehouseConfig;
import com.warehouse.module.adminops.service.AdminOpsService;
import com.warehouse.module.adminops.vo.AdminOrderListVO;
import com.warehouse.module.adminops.vo.AdminPackOrderCreateResultVO;
import com.warehouse.module.adminops.vo.AdminPackageVO;
import com.warehouse.module.adminops.vo.InStockUserVO;
import com.warehouse.module.adminops.vo.AdminWaybillVO;
import com.warehouse.module.adminops.vo.OrderPackDetailVO;
import com.warehouse.module.adminops.vo.OrderPickDetailVO;
import com.warehouse.module.adminops.vo.OrderQuoteDetailVO;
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
@PreAuthorize("hasRole('ADMIN')")
public class AdminOpsController {

    private final AdminOpsService adminOpsService;

    @GetMapping("/waybills")
    public Result<IPage<AdminWaybillVO>> waybillList(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword) {
        return Result.success(adminOpsService.pageWaybills(current, size, status, keyword));
    }

    @GetMapping("/packages")
    public Result<IPage<AdminPackageVO>> packageList(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String searchType,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo) {
        Integer statusInt = null;
        if (status != null && !status.equals("outbound")) {
            try { statusInt = Integer.parseInt(status); } catch (NumberFormatException ignored) {}
        }
        return Result.success(adminOpsService.pagePackages(current, size,
                "outbound".equals(status) ? null : statusInt,
                "outbound".equals(status), keyword, searchType, dateFrom, dateTo));
    }

    @GetMapping("/packages/in-stock-users")
    public Result<IPage<InStockUserVO>> inStockUsers(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo) {
        return Result.success(adminOpsService.pageInStockUsers(current, size, keyword, dateFrom, dateTo));
    }

    @GetMapping("/users/{userId}/in-stock-parcels")
    public Result<List<AdminPackageVO>> userInStockParcels(
            @PathVariable Long userId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String warehouseCode,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo) {
        return Result.success(adminOpsService.listUserInStockParcels(userId, keyword, warehouseCode, dateFrom, dateTo));
    }

    @GetMapping("/users/{userId}/addresses")
    public Result<List<Map<String, Object>>> userAddresses(@PathVariable Long userId) {
        return Result.success(adminOpsService.listUserAddresses(userId));
    }

    @PostMapping("/pack-orders")
    public Result<AdminPackOrderCreateResultVO> createPackOrder(@RequestBody AdminCreatePackOrderRequest request) {
        return Result.success(adminOpsService.createAdminPackOrder(request,
                SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole()));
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
            @RequestParam(required = false) LocalDate dateTo) {
        return Result.success(adminOpsService.pageOrders(current, size, status, keyword, userId, customerCode, dateFrom, dateTo));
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

    @PostMapping("/packages/return")
    public Result<Void> returnPackage(@Valid @RequestBody PackageReturnRequest request) {
        adminOpsService.returnPackage(request, SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole());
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
        adminOpsService.writeOperationLog(request, SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole());
        return Result.success();
    }
}
