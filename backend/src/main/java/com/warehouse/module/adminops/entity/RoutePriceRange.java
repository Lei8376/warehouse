package com.warehouse.module.adminops.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("route_price_ranges")
public class RoutePriceRange {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long routeId;
    private BigDecimal startWeight;
    private BigDecimal endWeight;
    private String type;
    private BigDecimal price;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer deleted;
}
