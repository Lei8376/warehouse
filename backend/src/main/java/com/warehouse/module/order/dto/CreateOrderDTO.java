package com.warehouse.module.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Schema(description = "创建打包订单请求")
public class CreateOrderDTO {

    @NotEmpty(message = "请至少选择一个包裹")
    @Schema(description = "选中的包裹ID列表（多包裹合并）", requiredMode = Schema.RequiredMode.REQUIRED)
    @Size(max = 100, message = "单次集运最多选择 100 个包裹")
    private List<@NotNull @Positive Long> parcelIds;

    @NotNull(message = "请选择运输线路") @Positive
    @Schema(description = "适用于目的国家或地区的运输线路ID")
    private Long channelId;

    @NotNull(message = "请填写商品申报") @Valid
    private CustomerShippingDeclaration declaration;

    @NotNull(message = "请选择本次集运收件地址")
    @Positive(message = "收件地址无效")
    private Long addressId;

    @Schema(description = "申报价值")
    private BigDecimal declaredValue;

    @Schema(description = "包裹备注")
    private String remark;

    @Schema(description = "是否去外包装")
    private Boolean svcRemovePackage = false;

    @Schema(description = "是否加固")
    private Boolean svcReinforce = false;

    @Schema(description = "是否拍照")
    private Boolean svcPhoto = false;
}
