package com.warehouse.module.reconcile.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Schema(description = "账单核对结果")
public class BillReconcileResultVO {

    @Schema(description = "账单ID")
    private Long billId;

    @Schema(description = "服务商类型")
    private String providerType;

    @Schema(description = "账单周期")
    private String billPeriod;

    @Schema(description = "账单总金额（服务商应收）")
    private BigDecimal billTotalAmount;

    @Schema(description = "我方系统预估总金额")
    private BigDecimal systemTotalAmount;

    @Schema(description = "总差异金额（正=服务商多收）")
    private BigDecimal totalDiffAmount;

    @Schema(description = "核对状态：2=已核对,3=有差异")
    private Integer status;

    @Schema(description = "有差异的明细列表")
    private List<DiffItemVO> diffItems;

    @Data
    @Schema(description = "差异明细行")
    public static class DiffItemVO {
        private String ourOrderNo;
        private String providerWaybill;
        private BigDecimal billAmount;
        private BigDecimal systemAmount;
        private BigDecimal diffAmount;
        private String diffReason;
    }
}
