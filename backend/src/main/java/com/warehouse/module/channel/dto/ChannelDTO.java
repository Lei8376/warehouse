package com.warehouse.module.channel.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "渠道新增/修改请求")
public class ChannelDTO {

    @NotBlank(message = "渠道名称不能为空")
    @Schema(description = "渠道名称")
    private String name;

    @NotBlank(message = "渠道代码不能为空")
    @Schema(description = "渠道代码（唯一）")
    private String code;

    @NotNull(message = "材积除数不能为空")
    @Min(value = 1, message = "材积除数必须大于0")
    @Schema(description = "材积除数（cm³/kg），常用5000或6000")
    private Integer volumeDivisor;

    @Schema(description = "渠道说明")
    private String description;

    @Schema(description = "排序权重")
    private Integer sortOrder;
}
