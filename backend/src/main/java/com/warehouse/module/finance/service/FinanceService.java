package com.warehouse.module.finance.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.warehouse.module.finance.dto.ReviewWithdrawDTO;
import com.warehouse.module.finance.dto.WithdrawApplyDTO;
import com.warehouse.module.finance.entity.FinanceLedger;
import com.warehouse.module.finance.entity.WithdrawApply;

import java.math.BigDecimal;

public interface FinanceService {

    /**
     * 支付成功后写入财务分账账本（由支付回调触发）
     */
    void recordLedger(Long orderId);

    IPage<FinanceLedger> ledgerList(Long agentId, Integer current, Integer size);

    BigDecimal agentBalance(Long agentId);

    void applyWithdraw(Long agentId, WithdrawApplyDTO dto);

    IPage<WithdrawApply> withdrawList(Long agentId, Integer current, Integer size);

    IPage<WithdrawApply> allWithdrawList(Integer current, Integer size, Integer status);

    void reviewWithdraw(Long adminId, ReviewWithdrawDTO dto);

    BigDecimal totalRevenue();
}
