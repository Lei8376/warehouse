package com.warehouse.module.agent.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "注册/创建货代请求")
public class RegisterAgentDTO {

    @NotBlank(message = "公司名称不能为空")
    @Schema(description = "公司名称")
    private String companyName;

    @Schema(description = "联系人姓名")
    private String contactName;

    @Schema(description = "联系人电话")
    private String contactPhone;

    @Schema(description = "结算费率（0~1，默认1.0）")
    private BigDecimal settlementRate;

    @Schema(description = "备注")
    private String remark;
}
