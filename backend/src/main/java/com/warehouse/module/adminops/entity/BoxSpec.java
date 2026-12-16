package com.warehouse.module.adminops.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("box_specs")
public class BoxSpec {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String warehouseCode;
    private BigDecimal tareKg;
    private BigDecimal cost;

    private String boxName;
    private BigDecimal length;
    private BigDecimal width;
    private BigDecimal height;
    private BigDecimal price;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer deleted;
}
