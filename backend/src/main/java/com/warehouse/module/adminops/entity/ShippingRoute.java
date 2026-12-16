package com.warehouse.module.adminops.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("shipping_routes")
public class ShippingRoute {
    @TableId(type = IdType.AUTO)
    private Long id;
    private BigDecimal minimumFee;

    private String routeName;
    private Long regionId;
    private Long expressId;
    private Long defaultCostChannelId;
    @com.baomidou.mybatisplus.annotation.TableField(updateStrategy = com.baomidou.mybatisplus.annotation.FieldStrategy.ALWAYS)
    private BigDecimal weightLimit;
    private Integer isGroupRoute;
    private Integer isRecommended;
    private Integer sortOrder;
    private Integer enabled;
    private String pricingScope;
    private String freightCalcMode;
    private BigDecimal volumeWeightFactor;
    private String billingMethod;
    private BigDecimal roundingUnit;
    private BigDecimal firstWeightPrice;
    private Integer firstWeightGram;
    private Integer additionalGram;
    private BigDecimal additionalPrice;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer deleted;
}
