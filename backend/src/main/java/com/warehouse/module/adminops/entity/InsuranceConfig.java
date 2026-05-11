package com.warehouse.module.adminops.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("insurance_configs")
public class InsuranceConfig {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String insuranceType;
    private BigDecimal percent;
    private BigDecimal fixedAmount;
    private BigDecimal maxAmount;
    private String description;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer deleted;
}
