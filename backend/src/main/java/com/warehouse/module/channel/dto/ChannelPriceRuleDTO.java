package com.warehouse.module.channel.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Schema(description = "渠道阶梯底价配置请求")
public class ChannelPriceRuleDTO {

    @NotNull(message = "渠道ID不能为空")
    @Schema(description = "渠道ID")
    private Long channelId;

    @Schema(description = "阶梯价格规则列表（会全量替换当前渠道的所有规则）")
    private List<PriceRuleItem> rules;

    @Data
    public static class PriceRuleItem {

        @NotNull(message = "重量区间起不能为空")
        @DecimalMin(value = "0", message = "重量区间起不能为负数")
        @Schema(description = "重量区间起（kg，含）")
        private BigDecimal minWeight;

        @Schema(description = "重量区间止（kg，不含，null=无上限）")
        private BigDecimal maxWeight;

        @NotNull(message = "首重不能为空")
        @Schema(description = "首重（kg）")
        private BigDecimal firstWeight;

        @NotNull(message = "首重价格不能为空")
        @DecimalMin(value = "0", message = "首重价格不能为负数")
        @Schema(description = "首重价格（元）")
        private BigDecimal firstPrice;

        @NotNull(message = "续重单位不能为空")
        @Schema(description = "续重单位（kg）")
        private BigDecimal additionalWeight;

        @NotNull(message = "续重单价不能为空")
        @DecimalMin(value = "0", message = "续重单价不能为负数")
        @Schema(description = "续重单价（元/单位）")
        private BigDecimal additionalPrice;
    }
}
