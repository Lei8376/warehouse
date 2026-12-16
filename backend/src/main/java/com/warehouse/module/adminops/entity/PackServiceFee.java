package com.warehouse.module.adminops.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("pack_service_fees")
public class PackServiceFee {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String warehouseCode;
    private String category;
    private String unit;
    private BigDecimal cost;

    private String name;
    private BigDecimal price;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer deleted;
}
