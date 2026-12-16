package com.warehouse.module.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.AssertTrue;
import com.warehouse.security.CompanyModule;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "管理员创建账号请求")
public class CreateUserRequest {

    @NotBlank(message = "用户名不能为空")
    @Size(min = 2, max = 30, message = "用户名长度 2~30 位")
    @Schema(description = "用户名（登录账号）")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 8, max = 72, message = "密码至少 8 个字符，最多 72 个字节")
    @Schema(description = "初始密码")
    private String password;

    @Schema(description = "真实姓名")
    private String realName;

    @Schema(description = "手机号")
    private String phone;

    @NotBlank(message = "角色不能为空")
    @Pattern(regexp = "COMPANY_STAFF|USER|AGENT", message = "请选择可创建的账号类型")
    @Schema(description = "角色：ADMIN=管理员, USER=普通用户, AGENT=货代")
    private String role;

    private java.util.Set<@NotNull CompanyModule> modules = java.util.Set.of();

    @AssertTrue(message = "密码最多 72 个 UTF-8 字节")
    public boolean isPasswordWithinByteLimit() {
        return password == null || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72;
    }
}
