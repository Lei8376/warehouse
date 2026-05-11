package com.warehouse.module.finance.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("withdraw_apply")
public class WithdrawApply {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long agentId;
    private BigDecimal amount;
    private String bankName;
    private String bankAccount;
    private String bankHolder;
    private Integer status;
    private String applyRemark;
    private String reviewRemark;
    private Long reviewerId;
    private LocalDateTime reviewTime;
    private LocalDateTime remitTime;
    private String remitProof;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
