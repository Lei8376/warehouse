package com.warehouse.module.abnormal.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "处理异常件工单请求")
public class ResolveAbnormalDTO {

    @NotNull(message = "工单ID不能为空")
    @Schema(description = "工单ID")
    private Long ticketId;

    @NotBlank(message = "客户处置方式不能为空")
    @Schema(description = "客户处置方式：RESEND=重新发货 / ABANDON=放弃 / RETURN=退回寄件人")
    private String customerAction;

    @Schema(description = "处理结果说明")
    private String resolution;
}
