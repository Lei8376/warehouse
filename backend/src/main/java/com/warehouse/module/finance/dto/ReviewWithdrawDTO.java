package com.warehouse.module.finance.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "审批提现申请请求")
public class ReviewWithdrawDTO {

    @NotNull(message = "申请ID不能为空")
    @Schema(description = "提现申请ID")
    private Long applyId;

    @NotNull(message = "审批结果不能为空")
    @Schema(description = "审批结果：1=通过, 2=拒绝")
    private Integer result;

    @Schema(description = "审批备注")
    private String reviewRemark;

    @Schema(description = "打款凭证URL（通过后填写）")
    private String remitProof;
}
