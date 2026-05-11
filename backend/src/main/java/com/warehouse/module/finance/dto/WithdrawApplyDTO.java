package com.warehouse.module.finance.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "提现申请请求")
public class WithdrawApplyDTO {

    @NotNull(message = "提现金额不能为空")
    @DecimalMin(value = "1.00", message = "提现金额最低1元")
    @Schema(description = "申请提现金额", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal amount;

    @NotBlank(message = "收款银行不能为空")
    @Schema(description = "收款银行名称")
    private String bankName;

    @NotBlank(message = "收款账号不能为空")
    @Schema(description = "银行账号")
    private String bankAccount;

    @NotBlank(message = "户名不能为空")
    @Schema(description = "账户户名")
    private String bankHolder;

    @Schema(description = "申请备注")
    private String applyRemark;
}
