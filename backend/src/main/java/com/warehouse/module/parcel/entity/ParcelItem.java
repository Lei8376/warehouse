package com.warehouse.module.parcel.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 包裹商品明细表（对应中国邮政接口 cargo 节点）
 * 每一条记录代表一个包裹中的一种商品，用于海关申报
 */
@Data
@TableName("parcel_item")
@Schema(description = "包裹商品明细")
public class ParcelItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    @Schema(description = "关联包裹ID")
    private Long parcelId;

    @Schema(description = "商品中文名称（用于海关申报）")
    private String cargoName;

    @Schema(description = "商品英文名称（中国邮政接口必填）")
    private String cargoNameEn;

    @Schema(description = "商品类型中文名称")
    private String cargoTypeName;

    @Schema(description = "商品类型英文名称")
    private String cargoTypeNameEn;

    @Schema(description = "商品产地（默认CN）")
    private String cargoOriginName;

    @Schema(description = "商品HS税号（海关商品编码）")
    private String cargoSerial;

    @Schema(description = "商品数量")
    private Integer cargoQuantity;

    @Schema(description = "商品单价（美元）")
    private BigDecimal cargoValue;

    @Schema(description = "申报价值（美元，可与单价相同）")
    private BigDecimal cost;

    @Schema(description = "商品申报币制（默认USD）")
    private String cargoCurrency;

    @Schema(description = "商品重量（克）")
    private Integer carogoWeight;

    @Schema(description = "商品描述/内件成分（中国邮政国际邮件必填）")
    private String cargoDescription;

    @Schema(description = "计量单位（默认：个）")
    private String unit;

    @Schema(description = "内件规格")
    private String intemsize;

    @Schema(description = "申报总价（= 单价 × 数量，货满舱 ToTalPrice 必填）")
    private BigDecimal totalPrice;

    @Schema(description = "是否带电（商品行级，货满舱 IsBattery）")
    private Boolean isBattery;

    @Schema(description = "是否带磁（货满舱 IsMagnet，影响航空安检）")
    private Boolean isMagnet;

    @Schema(description = "是否液体（货满舱 IsLiquid）")
    private Boolean isLiquid;

    @Schema(description = "是否粉末（货满舱 IsPowder）")
    private Boolean isPowder;

    @Schema(description = "电池描述")
    private String batteryDescription;

    @Schema(description = "商品图片URL")
    private String imageUrl;

    @Schema(description = "材质")
    private String material;

    @Schema(description = "品牌")
    private String brand;

    @Schema(description = "规格")
    private String spec;

    @Schema(description = "ASIN 编码")
    private String asinCode;

    @Schema(description = "原产国代码（默认 CN）")
    private String originCountryCode;

    @Schema(description = "发货箱号（发货时自动赋值：orderNo-序号）")
    private String boxNo;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
