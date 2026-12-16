package com.warehouse.module.reconcile.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.warehouse.common.Result;
import com.warehouse.module.reconcile.dto.CreateBillDTO;
import com.warehouse.module.reconcile.entity.ProviderBill;
import com.warehouse.module.reconcile.entity.ProviderBillItem;
import com.warehouse.module.reconcile.service.ReconcileService;
import com.warehouse.module.reconcile.vo.BillReconcileResultVO;
import com.warehouse.security.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "服务商对账", description = "导入服务商账单、自动核对与差异分析（管理员专属）")
@RestController
@RequestMapping("/admin/reconcile")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('MODULE_FINANCE')")
public class ReconcileController {

    private final ReconcileService reconcileService;

    @Operation(summary = "手动录入服务商账单",
               description = "将货满舱/中邮发来的账单逐行录入或批量导入，系统保存后等待核对")
    @PostMapping("/bill/create")
    public Result<ProviderBill> createBill(@Valid @RequestBody CreateBillDTO dto) {
        Long operatorId = SecurityUtil.getCurrentUserId();
        return Result.success(reconcileService.createBill(dto, operatorId));
    }

    @Operation(summary = "触发账单自动核对",
               description = "将账单每条明细与系统财务账本（finance_ledger）自动匹配，计算差异")
    @PostMapping("/bill/{billId}/reconcile")
    public Result<BillReconcileResultVO> reconcile(@PathVariable Long billId) {
        Long operatorId = SecurityUtil.getCurrentUserId();
        return Result.success(reconcileService.reconcile(billId, operatorId));
    }

    @Operation(summary = "账单列表")
    @GetMapping("/bill/list")
    public Result<IPage<ProviderBill>> billList(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer current,
            @Parameter(description = "每页大小") @RequestParam(defaultValue = "20") Integer size,
            @Parameter(description = "服务商类型：HUOMC/CHINA_POST")
            @RequestParam(required = false) String providerType,
            @Parameter(description = "状态：0=待核对,1=核对中,2=已核对,3=有差异")
            @RequestParam(required = false) Integer status) {
        return Result.success(reconcileService.billList(current, size, providerType, status));
    }

    @Operation(summary = "账单明细列表")
    @GetMapping("/bill/{billId}/items")
    public Result<List<ProviderBillItem>> billItems(@PathVariable Long billId) {
        return Result.success(reconcileService.billItems(billId));
    }

    @Operation(summary = "账单核对结果（差异报告）",
               description = "查看已核对账单的差异明细，用于财务审计和服务商沟通")
    @GetMapping("/bill/{billId}/result")
    public Result<BillReconcileResultVO> billResult(@PathVariable Long billId) {
        return Result.success(reconcileService.billResult(billId));
    }
}
