package com.warehouse.module.wms.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
@Schema(description = "称重计费快照结果")
public class WeighResultVO {

    @Schema(description = "订单ID")
    private Long orderId;

    @Schema(description = "订单号")
    private String orderNo;

    @Schema(description = "实际重量（kg）")
    private BigDecimal actualWeight;

    @Schema(description = "材积重量（kg）")
    private BigDecimal volumeWeight;

    @Schema(description = "计费重量（取较大值）")
    private BigDecimal billingWeight;

    @Schema(description = "平台底价运费（元）")
    private BigDecimal baseFreight;

    @Schema(description = "货代加价（元）")
    private BigDecimal agentMarkup;

    @Schema(description = "增值服务费（元）")
    private BigDecimal valueAddedFee;

    @Schema(description = "订单总金额（元）")
    private BigDecimal totalAmount;

    @Schema(description = "燃油附加费（货满舱费用试算返回，元）")
    private BigDecimal fuelSurcharge;

    @Schema(description = "偏远地区附加费（元）")
    private BigDecimal remoteSurcharge;

    @Schema(description = "其他附加费明细（JSON，如：[{\"name\":\"挂号费\",\"amount\":5}]）")
    private String otherFeeDetail;

    @Schema(description = "供应商计费重量（KG，货满舱返回的 chargeValue）")
    private BigDecimal chargeWeight;

    @Schema(description = "货满舱运单号（serverHawbCode）")
    private String providerWaybillNo;
}
