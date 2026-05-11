package com.warehouse.module.agent.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Schema(description = "货代信息视图")
public class AgentVO {
    private Long id;
    private Long userId;
    private String username;
    private String companyName;
    private String contactName;
    private String contactPhone;
    private String inviteCode;
    private BigDecimal settlementRate;
    private BigDecimal deposit;
    private Integer status;
    private String remark;
    private LocalDateTime createdAt;
    /** 旗下绑定用户数 */
    private long userCount;
}
