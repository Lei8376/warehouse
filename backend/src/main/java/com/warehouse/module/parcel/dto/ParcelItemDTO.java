package com.warehouse.module.parcel.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "包裹商品明细（用于海关申报）")
public class ParcelItemDTO {

    @NotBlank(message = "商品中文名称不能为空")
    @Schema(description = "商品中文名称", requiredMode = Schema.RequiredMode.REQUIRED)
    private String cargoName;

    @NotBlank(message = "商品英文名称不能为空（邮政接口必填）")
    @Schema(description = "商品英文名称", requiredMode = Schema.RequiredMode.REQUIRED)
    private String cargoNameEn;

    @Schema(description = "商品类型中文名称（如：电子产品）")
    private String cargoTypeName;

    @Schema(description = "商品类型英文名称（如：Electronics）")
    private String cargoTypeNameEn;

    @Schema(description = "商品产地（默认CN）")
    private String cargoOriginName;

    @Schema(description = "HS税号（海关商品编码，如有）")
    private String cargoSerial;

    @NotNull(message = "商品数量不能为空")
    @Min(value = 1, message = "数量至少为1")
    @Schema(description = "商品数量", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer cargoQuantity;

    @NotNull(message = "商品单价不能为空")
    @DecimalMin(value = "0.01", message = "商品单价必须大于0")
    @Schema(description = "商品单价（美元）", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal cargoValue;

    @Schema(description = "申报价值（美元，默认与单价相同）")
    private BigDecimal cost;

    @Schema(description = "商品申报币制（默认USD）")
    private String cargoCurrency;

    @Schema(description = "商品重量（克）")
    private Integer carogoWeight;

    @Schema(description = "商品描述/内件成分（如：棉质T恤）")
    private String cargoDescription;

    @Schema(description = "计量单位（默认：个）")
    private String unit;

    @Schema(description = "申报总价（= 单价 × 数量，货满舱 ToTalPrice 必填字段，不填则自动计算）")
    private BigDecimal totalPrice;

    @Schema(description = "是否带电（商品行级，影响航空安检路由）")
    private Boolean isBattery;

    @Schema(description = "是否带磁（货满舱 IsMagnet，影响航空安检）")
    private Boolean isMagnet;

    @Schema(description = "是否液体（货满舱 IsLiquid，影响危险品分类）")
    private Boolean isLiquid;

    @Schema(description = "是否粉末（货满舱 IsPowder，影响危险品分类）")
    private Boolean isPowder;

    @Schema(description = "电池描述（isBattery=true 时填写）")
    private String batteryDescription;

    @Schema(description = "商品图片URL")
    private String imageUrl;

    @Schema(description = "材质")
    private String material;

    @Schema(description = "品牌")
    private String brand;

    @Schema(description = "规格")
    private String spec;

    @Schema(description = "ASIN 编码（亚马逊商品）")
    private String asinCode;

    @Schema(description = "原产国代码（默认 CN）")
    private String originCountryCode;
}
