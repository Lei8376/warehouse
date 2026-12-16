package com.warehouse.module.finance.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.warehouse.common.Result;
import com.warehouse.module.agent.entity.Agent;
import com.warehouse.module.agent.mapper.AgentMapper;
import com.warehouse.module.finance.dto.ReviewWithdrawDTO;
import com.warehouse.module.finance.dto.WithdrawApplyDTO;
import com.warehouse.module.finance.entity.FinanceLedger;
import com.warehouse.module.finance.entity.WithdrawApply;
import com.warehouse.module.finance.service.FinanceService;
import com.warehouse.security.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@Tag(name = "财务结算", description = "利润明细、提现申请、管理员审批")
@RestController
@RequiredArgsConstructor
public class FinanceController {

    private final FinanceService financeService;
    private final AgentMapper agentMapper;

    // ---- 货代端 ----

    @Operation(summary = "货代利润账单")
    @GetMapping("/agent/finance/ledger")
    @PreAuthorize("hasRole('AGENT')")
    public Result<IPage<FinanceLedger>> agentLedger(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "20") Integer size) {
        Long userId = SecurityUtil.getCurrentUserId();
        Agent agent = agentMapper.findByUserId(userId);
        return Result.success(financeService.ledgerList(agent.getId(), current, size));
    }

    @Operation(summary = "货代可提现余额")
    @GetMapping("/agent/finance/balance")
    @PreAuthorize("hasRole('AGENT')")
    public Result<BigDecimal> agentBalance() {
        Long userId = SecurityUtil.getCurrentUserId();
        Agent agent = agentMapper.findByUserId(userId);
        return Result.success(financeService.agentBalance(agent.getId()));
    }

    @Operation(summary = "申请提现")
    @PostMapping("/agent/finance/withdraw")
    @PreAuthorize("hasRole('AGENT')")
    public Result<Void> applyWithdraw(@Valid @RequestBody WithdrawApplyDTO dto) {
        Long userId = SecurityUtil.getCurrentUserId();
        Agent agent = agentMapper.findByUserId(userId);
        financeService.applyWithdraw(agent.getId(), dto);
        return Result.success();
    }

    @Operation(summary = "我的提现申请记录")
    @GetMapping("/agent/finance/withdraw/list")
    @PreAuthorize("hasRole('AGENT')")
    public Result<IPage<WithdrawApply>> myWithdrawList(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size) {
        Long userId = SecurityUtil.getCurrentUserId();
        Agent agent = agentMapper.findByUserId(userId);
        return Result.success(financeService.withdrawList(agent.getId(), current, size));
    }

    // ---- 管理员端 ----

    @Operation(summary = "全平台收款流水")
    @GetMapping("/admin/finance/ledger")
    @PreAuthorize("hasAuthority('MODULE_FINANCE')")
    public Result<IPage<FinanceLedger>> allLedger(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "20") Integer size) {
        return Result.success(financeService.ledgerList(null, current, size));
    }

    @Operation(summary = "全平台总收入")
    @GetMapping("/admin/finance/total-revenue")
    @PreAuthorize("hasAuthority('MODULE_FINANCE')")
    public Result<BigDecimal> totalRevenue() {
        return Result.success(financeService.totalRevenue());
    }

    @Operation(summary = "提现申请列表（管理员）")
    @GetMapping("/admin/finance/withdraw/list")
    @PreAuthorize("hasAuthority('MODULE_FINANCE')")
    public Result<IPage<WithdrawApply>> allWithdrawList(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) Integer status) {
        return Result.success(financeService.allWithdrawList(current, size, status));
    }

    @Operation(summary = "审批提现申请")
    @PostMapping("/admin/finance/withdraw/review")
    @PreAuthorize("hasAuthority('MODULE_FINANCE')")
    public Result<Void> reviewWithdraw(@Valid @RequestBody ReviewWithdrawDTO dto) {
        Long adminId = SecurityUtil.getCurrentUserId();
        financeService.reviewWithdraw(adminId, dto);
        return Result.success();
    }
}
