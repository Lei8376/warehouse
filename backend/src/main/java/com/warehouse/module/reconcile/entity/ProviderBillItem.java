package com.warehouse.module.reconcile.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("provider_bill_item")
@Schema(description = "服务商账单明细（按运单）")
public class ProviderBillItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    @Schema(description = "关联账单ID")
    private Long billId;

    @Schema(description = "我方订单号")
    private String ourOrderNo;

    @Schema(description = "服务商运单号（serverHawbCode）")
    private String providerWaybill;

    @Schema(description = "末端渠道运单号")
    private String channelWaybill;

    @Schema(description = "计费重量 KG")
    private BigDecimal chargeWeight;

    @Schema(description = "运费")
    private BigDecimal freightAmount;

    @Schema(description = "燃油附加费")
    private BigDecimal fuelSurcharge;

    @Schema(description = "偏远附加费")
    private BigDecimal remoteSurcharge;

    @Schema(description = "其他费用")
    private BigDecimal otherFee;

    @Schema(description = "账单合计金额")
    private BigDecimal totalAmount;

    @Schema(description = "我方系统预估金额")
    private BigDecimal systemAmount;

    @Schema(description = "差额（正=服务商多收）")
    private BigDecimal diffAmount;

    @Schema(description = "差异原因备注")
    private String diffReason;

    @Schema(description = "状态：0=待核对,1=已核对,2=有差异")
    private Integer status;
}
