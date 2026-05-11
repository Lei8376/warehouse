package com.warehouse.module.channel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("agent_price_rule")
public class AgentPriceRule {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long agentId;
    private Long channelId;

    /**
     * 加价类型：FIXED=固定金额, PERCENT=百分比
     * FIXED: markupValue = 加价元数（如 5.00 表示加 5 元）
     * PERCENT: markupValue = 比例（如 0.15 表示加价 15%）
     */
    private String markupType;
    private BigDecimal markupValue;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
