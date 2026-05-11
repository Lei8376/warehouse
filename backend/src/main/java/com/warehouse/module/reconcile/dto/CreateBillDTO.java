package com.warehouse.module.reconcile.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Schema(description = "手动录入服务商账单请求")
public class CreateBillDTO {

    @NotBlank(message = "服务商类型不能为空")
    @Schema(description = "服务商类型：HUOMC / CHINA_POST")
    private String providerType;

    @NotBlank(message = "账单周期不能为空")
    @Schema(description = "账单周期，如 2026-04")
    private String billPeriod;

    @Schema(description = "服务商账单号（选填）")
    private String billNo;

    @Schema(description = "币种，默认 CNY")
    private String currencyCode;

    @Schema(description = "原始账单文件URL")
    private String fileUrl;

    @Schema(description = "备注")
    private String remark;

    @NotEmpty(message = "账单明细不能为空")
    @Schema(description = "账单明细列表")
    private List<BillItemDTO> items;

    @Data
    @Schema(description = "账单明细行")
    public static class BillItemDTO {

        @NotBlank(message = "我方订单号不能为空")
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

        @Schema(description = "服务商账单行合计金额")
        private BigDecimal totalAmount;
    }
}
