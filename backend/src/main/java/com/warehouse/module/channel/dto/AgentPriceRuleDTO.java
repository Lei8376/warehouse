package com.warehouse.module.channel.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "货代加价规则设置请求")
public class AgentPriceRuleDTO {

    @NotNull(message = "渠道ID不能为空")
    @Schema(description = "渠道ID")
    private Long channelId;

    @NotBlank(message = "加价类型不能为空")
    @Pattern(regexp = "FIXED|PERCENT", message = "加价类型只能为FIXED或PERCENT")
    @Schema(description = "加价类型：FIXED=固定金额, PERCENT=百分比（如0.15表示15%）")
    private String markupType;

    @NotNull(message = "加价值不能为空")
    @Schema(description = "加价值（FIXED时单位为元，PERCENT时为小数如0.15）")
    private BigDecimal markupValue;
}
