package com.warehouse.module.agent.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Schema(description = "货代旗下用户视图")
public class AgentCustomerVO {
    private Long userId;
    private String username;
    private String realName;
    private String phone;
    private Integer status;
    private LocalDateTime lastLoginTime;
    private LocalDateTime bindTime;
    /** 该用户在该货代下的订单数 */
    private long orderCount;
}
