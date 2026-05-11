package com.warehouse.module.channel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("channel_price_rule")
public class ChannelPriceRule {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long channelId;
    private BigDecimal minWeight;
    private BigDecimal maxWeight;
    private BigDecimal firstWeight;
    private BigDecimal firstPrice;
    private BigDecimal additionalWeight;
    private BigDecimal additionalPrice;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
