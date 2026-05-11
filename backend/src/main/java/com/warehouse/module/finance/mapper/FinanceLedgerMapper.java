package com.warehouse.module.finance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.warehouse.module.finance.entity.FinanceLedger;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;

@Mapper
public interface FinanceLedgerMapper extends BaseMapper<FinanceLedger> {

    @Select("SELECT COALESCE(SUM(agent_profit), 0) FROM finance_ledger WHERE agent_id = #{agentId} AND settle_status = 1")
    BigDecimal sumAgentSettledProfit(@Param("agentId") Long agentId);

    @Select("SELECT COALESCE(SUM(agent_profit), 0) FROM finance_ledger WHERE agent_id = #{agentId} AND settle_status = 0")
    BigDecimal sumAgentUnsettledProfit(@Param("agentId") Long agentId);

    @Select("SELECT COALESCE(SUM(total_amount), 0) FROM finance_ledger")
    BigDecimal sumTotalRevenue();
}
