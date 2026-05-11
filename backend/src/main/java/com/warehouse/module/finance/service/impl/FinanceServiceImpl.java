package com.warehouse.module.finance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.warehouse.common.BusinessException;
import com.warehouse.common.ErrorCode;
import com.warehouse.module.finance.dto.ReviewWithdrawDTO;
import com.warehouse.module.finance.dto.WithdrawApplyDTO;
import com.warehouse.module.finance.entity.FinanceLedger;
import com.warehouse.module.finance.entity.WithdrawApply;
import com.warehouse.module.finance.mapper.FinanceLedgerMapper;
import com.warehouse.module.finance.mapper.WithdrawApplyMapper;
import com.warehouse.module.finance.service.FinanceService;
import com.warehouse.module.order.entity.PackOrder;
import com.warehouse.module.order.mapper.PackOrderMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class FinanceServiceImpl implements FinanceService {

    private final FinanceLedgerMapper ledgerMapper;
    private final WithdrawApplyMapper withdrawMapper;
    private final PackOrderMapper orderMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recordLedger(Long orderId) {
        PackOrder order = orderMapper.selectById(orderId);
        if (order == null) return;

        FinanceLedger existing = ledgerMapper.selectOne(
                new LambdaQueryWrapper<FinanceLedger>().eq(FinanceLedger::getOrderId, orderId)
        );
        if (existing != null) {
            log.warn("订单 {} 已存在财务记录，跳过重复写入", orderId);
            return;
        }

        FinanceLedger ledger = new FinanceLedger();
        ledger.setOrderId(orderId);
        ledger.setUserId(order.getUserId());
        ledger.setAgentId(order.getAgentId());
        ledger.setTotalAmount(order.getTotalAmount() != null ? order.getTotalAmount() : BigDecimal.ZERO);
        ledger.setBaseFreight(order.getBaseFreight() != null ? order.getBaseFreight() : BigDecimal.ZERO);
        ledger.setAgentProfit(order.getAgentMarkup() != null ? order.getAgentMarkup() : BigDecimal.ZERO);
        ledger.setValueAddedFee(order.getValueAddedFee() != null ? order.getValueAddedFee() : BigDecimal.ZERO);
        ledger.setSettleStatus(0);
        ledgerMapper.insert(ledger);
        log.info("订单 {} 财务分账写入完成，货代利润：{}", orderId, ledger.getAgentProfit());
    }

    @Override
    public IPage<FinanceLedger> ledgerList(Long agentId, Integer current, Integer size) {
        Page<FinanceLedger> page = new Page<>(current, size);
        LambdaQueryWrapper<FinanceLedger> wrapper = new LambdaQueryWrapper<FinanceLedger>()
                .eq(agentId != null, FinanceLedger::getAgentId, agentId)
                .orderByDesc(FinanceLedger::getCreatedAt);
        return ledgerMapper.selectPage(page, wrapper);
    }

    @Override
    public BigDecimal agentBalance(Long agentId) {
        return ledgerMapper.sumAgentUnsettledProfit(agentId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void applyWithdraw(Long agentId, WithdrawApplyDTO dto) {
        BigDecimal balance = agentBalance(agentId);
        if (dto.getAmount().compareTo(balance) > 0) {
            throw new BusinessException(ErrorCode.FINANCE_BALANCE_INSUFFICIENT);
        }
        if (dto.getAmount().compareTo(BigDecimal.ONE) < 0) {
            throw new BusinessException(ErrorCode.WITHDRAW_AMOUNT_INVALID);
        }

        WithdrawApply apply = new WithdrawApply();
        apply.setAgentId(agentId);
        apply.setAmount(dto.getAmount());
        apply.setBankName(dto.getBankName());
        apply.setBankAccount(dto.getBankAccount());
        apply.setBankHolder(dto.getBankHolder());
        apply.setApplyRemark(dto.getApplyRemark());
        apply.setStatus(0);
        withdrawMapper.insert(apply);
        log.info("货代 {} 申请提现 {} 元", agentId, dto.getAmount());
    }

    @Override
    public IPage<WithdrawApply> withdrawList(Long agentId, Integer current, Integer size) {
        Page<WithdrawApply> page = new Page<>(current, size);
        return withdrawMapper.selectPage(page, new LambdaQueryWrapper<WithdrawApply>()
                .eq(WithdrawApply::getAgentId, agentId)
                .orderByDesc(WithdrawApply::getCreatedAt));
    }

    @Override
    public IPage<WithdrawApply> allWithdrawList(Integer current, Integer size, Integer status) {
        Page<WithdrawApply> page = new Page<>(current, size);
        return withdrawMapper.selectPage(page, new LambdaQueryWrapper<WithdrawApply>()
                .eq(status != null, WithdrawApply::getStatus, status)
                .orderByDesc(WithdrawApply::getCreatedAt));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reviewWithdraw(Long adminId, ReviewWithdrawDTO dto) {
        WithdrawApply apply = withdrawMapper.selectById(dto.getApplyId());
        if (apply == null || apply.getStatus() != 0) {
            throw new BusinessException("提现申请不存在或已处理");
        }
        int newStatus = dto.getResult() == 1 ? 1 : 2;
        LambdaUpdateWrapper<WithdrawApply> update = new LambdaUpdateWrapper<WithdrawApply>()
                .eq(WithdrawApply::getId, dto.getApplyId())
                .set(WithdrawApply::getStatus, newStatus)
                .set(WithdrawApply::getReviewRemark, dto.getReviewRemark())
                .set(WithdrawApply::getReviewerId, adminId)
                .set(WithdrawApply::getReviewTime, LocalDateTime.now());

        if (dto.getResult() == 1 && dto.getRemitProof() != null) {
            update.set(WithdrawApply::getRemitProof, dto.getRemitProof())
                  .set(WithdrawApply::getRemitTime, LocalDateTime.now())
                  .set(WithdrawApply::getStatus, 3);

            // 标记对应账本为已结算
            ledgerMapper.update(null, new LambdaUpdateWrapper<FinanceLedger>()
                    .eq(FinanceLedger::getAgentId, apply.getAgentId())
                    .eq(FinanceLedger::getSettleStatus, 0)
                    .set(FinanceLedger::getSettleStatus, 1)
                    .set(FinanceLedger::getSettleTime, LocalDateTime.now()));
        }
        withdrawMapper.update(null, update);
        log.info("管理员 {} 审批提现申请 {}，结果：{}", adminId, dto.getApplyId(), newStatus);
    }

    @Override
    public BigDecimal totalRevenue() {
        return ledgerMapper.sumTotalRevenue();
    }
}
