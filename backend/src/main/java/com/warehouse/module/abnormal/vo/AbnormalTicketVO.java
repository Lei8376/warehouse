package com.warehouse.module.abnormal.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Schema(description = "异常件工单详情")
public class AbnormalTicketVO {

    private Long id;
    private String ticketNo;
    private Long parcelId;

    @Schema(description = "包裹追踪号（冗余展示）")
    private String trackingNo;

    @Schema(description = "归属用户名")
    private String username;

    private String orderNo;
    private String abnormalType;
    private String abnormalTypeName;
    private String description;
    private Integer status;
    private String statusName;
    private String customerAction;
    private String resolution;
    private Long handlerId;
    private String handlerName;
    private LocalDateTime resolvedAt;
    private LocalDateTime createdAt;
}
