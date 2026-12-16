package com.warehouse.module.order.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("pack_order_box")
public class PackOrderBox {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private String boxNo;
    private String trackingNo;
    private BigDecimal sealedWeight;
    private BigDecimal sealedLengthCm;
    private BigDecimal sealedWidthCm;
    private BigDecimal sealedHeightCm;
    private String carrierTrackNo;
    @com.fasterxml.jackson.annotation.JsonIgnore
    private String carrierLabelUrl;
    private LocalDateTime dispatchedAt;
    private Long boxSpecId;
    private Long routeId;
    private Long serviceFeeId;
    private Long insuranceConfigId;
    private Long channelId;
    private BigDecimal actualWeight;
    private BigDecimal weight;
    private BigDecimal lengthCm;
    private BigDecimal widthCm;
    private BigDecimal heightCm;
    private BigDecimal volumeM3;
    private BigDecimal volumeWeight;
    private BigDecimal billingWeight;
    private BigDecimal density;
    private String routeName;
    private String serviceOption;
    private BigDecimal customFee;
    private BigDecimal routeFee;
    private BigDecimal operationFee;
    private BigDecimal boxFee;
    private BigDecimal insuranceFee;
    private BigDecimal totalAmount;
    private String imagesJson;
    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
