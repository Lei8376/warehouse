package com.warehouse.module.finance.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("finance_ledger")
public class FinanceLedger {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private Long userId;
    private Long agentId;
    private BigDecimal totalAmount;
    private BigDecimal baseFreight;
    private BigDecimal agentProfit;
    private BigDecimal valueAddedFee;
    private Integer settleStatus;
    private LocalDateTime settleTime;

    /** 货满舱供应商运单号（用于对账） */
    private String providerWaybillNo;

    /** 供应商计费重量（KG，货满舱 chargeValue） */
    private BigDecimal chargeWeight;

    /** 燃油附加费（货满舱 otherFee 中的燃油费分项） */
    private BigDecimal fuelSurcharge;

    /** 偏远地区附加费 */
    private BigDecimal remoteSurcharge;

    /** 其他附加费明细快照（JSON，防止字段遗漏导致对账差异） */
    private String otherFeeDetail;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
