package com.warehouse.module.freight.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "运费试算报价结果")
public class FreightQuoteVO {

    @Schema(description = "运输方式代码")
    private String productCode;

    @Schema(description = "运输方式名称")
    private String productName;

    @Schema(description = "时效（如：7-15工作日）")
    private String aging;

    @Schema(description = "运费")
    private Double freightAmount;

    @Schema(description = "运费币种")
    private String freightCurrencyCode;

    @Schema(description = "合计金额")
    private Double totalAmount;

    @Schema(description = "计费重量值")
    private Double chargeValue;

    @Schema(description = "计费单位，如 KG")
    private String chargeUnit;

    @Schema(description = "单价")
    private Double unitPrice;

    @Schema(description = "体积系数")
    private Integer volumeCoefficient;

    @Schema(description = "计费公式说明")
    private String formula;

    @Schema(description = "产品备注")
    private String remark;

    @Schema(description = "附加费明细（燃油费/偏远附加费等）")
    private List<OtherFeeVO> otherFees;

    @Data
    @Schema(description = "附加费明细")
    public static class OtherFeeVO {
        private String feeKindName;
        private Double amount;
        private String currencyCode;
    }
}
