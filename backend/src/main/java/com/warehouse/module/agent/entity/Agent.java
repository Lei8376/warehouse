package com.warehouse.module.agent.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("agent")
@Schema(description = "货代机构实体")
public class Agent {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;
    private String companyName;
    private String contactName;
    private String contactPhone;
    private String inviteCode;
    private BigDecimal settlementRate;
    private BigDecimal deposit;
    private Integer status;
    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
