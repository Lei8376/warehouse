package com.warehouse.module.order.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("order_logs")
public class OrderLogEntry {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private String orderNo;
    private String operationType;
    private String description;
    private String extraJson;
    private Long operatorId;
    private String operatorRole;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
