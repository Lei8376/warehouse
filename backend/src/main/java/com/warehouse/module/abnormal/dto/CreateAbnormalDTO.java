package com.warehouse.module.abnormal.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "创建异常件工单请求")
public class CreateAbnormalDTO {

    @NotNull(message = "包裹ID不能为空")
    @Schema(description = "关联包裹ID")
    private Long parcelId;

    @Schema(description = "关联集运订单号（可选）")
    private String orderNo;

    @NotBlank(message = "问题类型不能为空")
    @Schema(description = "问题类型，见字典 ABNORMAL_TYPE：WEIGHT_MISMATCH/PROHIBITED/DAMAGED等")
    private String abnormalType;

    private boolean requireInStock;

    @NotBlank(message = "请填写问题描述")
    @Size(max = 500, message = "问题描述不能超过 500 字")
    @Schema(description = "问题详细描述")
    private String description;
}
