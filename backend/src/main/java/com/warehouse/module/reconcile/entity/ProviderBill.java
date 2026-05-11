package com.warehouse.module.reconcile.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("provider_bill")
@Schema(description = "服务商对账账单主表")
public class ProviderBill {

    @TableId(type = IdType.AUTO)
    private Long id;

    @Schema(description = "服务商账单号")
    private String billNo;

    @Schema(description = "服务商类型：HUOMC / CHINA_POST")
    private String providerType;

    @Schema(description = "账单周期，如 2026-04")
    private String billPeriod;

    @Schema(description = "账单总金额（服务商应收）")
    private BigDecimal totalAmount;

    @Schema(description = "币种，默认 CNY")
    private String currencyCode;

    @Schema(description = "状态：0=待核对,1=核对中,2=已核对,3=有差异")
    private Integer status;

    @Schema(description = "总差异金额（正=服务商多收）")
    private BigDecimal diffAmount;

    @Schema(description = "核对完成时间")
    private LocalDateTime reconcileTime;

    @Schema(description = "核对操作员ID")
    private Long reconcileBy;

    @Schema(description = "原始账单文件URL")
    private String fileUrl;

    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    public static class Status {
        public static final int PENDING     = 0;
        public static final int RECONCILING = 1;
        public static final int RECONCILED  = 2;
        public static final int HAS_DIFF    = 3;
    }
}
