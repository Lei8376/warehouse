package com.warehouse.module.auth.dto;

import jakarta.validation.constraints.AssertTrue;
import com.fasterxml.jackson.annotation.JsonAlias;
import java.nio.charset.StandardCharsets;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "注册请求参数")
public class RegisterRequest {

    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 20, message = "用户名需要 3–20 个字符")
    @Pattern(regexp = "[^\\s\\p{Cntrl}]+", message = "用户名不能含空格或控制字符")
    @Schema(description = "用户名", requiredMode = Schema.RequiredMode.REQUIRED)
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(max = 72, message = "密码输入过长")
    @Schema(description = "密码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String password;

    @AssertTrue(message = "新密码至少 8 个字符")
    public boolean isPasswordLongEnough() {
        return password == null || password.isBlank() || password.codePointCount(0, password.length()) >= 8;
    }

    @AssertTrue(message = "密码最多 72 字节，中文和表情占多个字节")
    public boolean isPasswordWithinByteLimit() {
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    @Schema(description = "真实姓名")
    @Size(max = 50, message = "姓名最多 50 个字符")
    private String realName;

    @Pattern(regexp = "^(?:1[3-9]\\d{9})?$", message = "手机号格式不正确")
    @Schema(description = "手机号")
    private String phone;

    @Schema(description = "邀请码（货代邀请链接中的agentCode，绑定货代）")
    @JsonAlias("inviteCode")
    @Size(max = 32, message = "邀请码最多 32 个字符")
    private String agentCode;
}
