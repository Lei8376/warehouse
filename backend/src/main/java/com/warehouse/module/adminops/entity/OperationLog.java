package com.warehouse.module.adminops.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("operation_log")
public class OperationLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String operationType;
    private String targetType;
    private String targetId;
    private String targetNo;
    private String description;
    private String extraJson;
    private Long operatorId;
    private String operatorRole;
    private LocalDateTime createdAt;
}
