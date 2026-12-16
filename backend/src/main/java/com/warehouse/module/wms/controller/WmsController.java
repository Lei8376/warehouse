package com.warehouse.module.wms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.warehouse.common.Result;
import com.warehouse.module.parcel.vo.ParcelVO;
import com.warehouse.module.wms.dto.AssignShipmentRequest;
import com.warehouse.module.wms.dto.ScanInStockRequest;
import com.warehouse.module.wms.dto.WeighPackRequest;
import com.warehouse.module.wms.service.WmsService;
import com.warehouse.module.wms.vo.ScanResultVO;
import com.warehouse.module.wms.vo.WeighResultVO;
import com.warehouse.security.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "WMS 仓储作业", description = "扫码入库、称重计费、发货出库（管理员专属）")
@RestController
@RequestMapping("/admin/wms")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('MODULE_SHIPPING')")
public class WmsController {

    private final WmsService wmsService;

    @Operation(summary = "扫码入库", description = "扫描国内快递单号完成入库，支持异常件登记")
    @PostMapping("/scan-in")
    public Result<ScanResultVO> scanInStock(@Valid @RequestBody ScanInStockRequest request) {
        Long operatorId = SecurityUtil.getCurrentUserId();
        return Result.success(wmsService.scanInStock(request, operatorId));
    }

    @Operation(summary = "称重计费录入", description = "录入包裹尺寸重量，系统自动触发计费快照（快照锁定后不可更改）")
    @PostMapping("/weigh")
    public Result<WeighResultVO> weighAndSnapshot(@Valid @RequestBody WeighPackRequest request) {
        Long operatorId = SecurityUtil.getCurrentUserId();
        return Result.success(wmsService.weighAndSnapshot(request, operatorId));
    }

    @Operation(summary = "分配国际干线单号", description = "取得运单和面单，等待扫描原入库快递单号确认发货")
    @PostMapping("/assign-shipment")
    public Result<Void> assignShipment(@Valid @RequestBody AssignShipmentRequest request) {
        Long operatorId = SecurityUtil.getCurrentUserId();
        wmsService.assignShipment(request, operatorId);
        return Result.success();
    }

    @PostMapping("/scan-shipment")
    public Result<WmsService.ShipScanResult> scanShipment(@Valid @RequestBody ShipmentScanRequest request) {
        return Result.success(wmsService.scanShipment(request.trackingNo(), SecurityUtil.getCurrentUserId()));
    }

    public record ShipmentScanRequest(
            @jakarta.validation.constraints.NotBlank(message = "请输入原入库快递单号")
            @jakarta.validation.constraints.Size(max = 64, message = "快递单号最多 64 个字符") String trackingNo) {}

    @Operation(summary = "包裹列表查询", description = "管理员查看全部包裹，支持按状态和关键词筛选")
    @GetMapping("/parcels")
    public Result<IPage<ParcelVO>> parcelList(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer current,
            @Parameter(description = "每页大小") @RequestParam(defaultValue = "20") Integer size,
            @Parameter(description = "包裹状态筛选") @RequestParam(required = false) Integer status,
            @Parameter(description = "关键词（快递单号）") @RequestParam(required = false) String keyword) {
        return Result.success(wmsService.pageParcelList(current, size, status, keyword));
    }

    @Operation(summary = "导出面单", description = "返回面单文件URL")
    @GetMapping("/label/{orderId}")
    public Result<String> exportLabel(@PathVariable Long orderId) {
        return Result.success(wmsService.exportLabel(orderId));
    }
}
