package com.warehouse.module.user.account;

import com.warehouse.common.Result;
import com.warehouse.security.SecurityUtil;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/account")
@RequiredArgsConstructor
public class SelfAccountController {
    private final SelfAccountService account;
    private static final String MOBILE = "1[3-9][0-9]{9}";

    @GetMapping("/access")
    public Result<SelfAccountService.Access> access() {
        return Result.success(account.access(SecurityUtil.getCurrentUserId()));
    }

    @GetMapping("/profile")
    public Result<SelfAccountService.Profile> profile() {
        return Result.success(account.profile(SecurityUtil.getCurrentUserId()));
    }

    @PutMapping("/profile")
    public Result<SelfAccountService.Profile> updateProfile(@Valid @RequestBody ProfileUpdate input) {
        return Result.success(account.updateProfile(SecurityUtil.getCurrentUserId(), input.realName(), input.email()));
    }

    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody PasswordChange input) {
        account.changePassword(SecurityUtil.getCurrentUserId(), input.currentPassword(), input.newPassword());
        return Result.success();
    }

    @PostMapping("/phone/code")
    public Result<Void> sendPhoneCode(@Valid @RequestBody PhoneCode input) {
        account.sendPhoneCode(SecurityUtil.getCurrentUserId(), input.currentPassword(), input.phone());
        return Result.success();
    }

    @PutMapping("/phone")
    public Result<SelfAccountService.Profile> updatePhone(@Valid @RequestBody PhoneChange input) {
        return Result.success(account.updatePhone(SecurityUtil.getCurrentUserId(), input.currentPassword(), input.phone(), input.code()));
    }

    public record ProfileUpdate(
            @Size(max = 50, message = "姓名最多 50 个字符") String realName,
            @Size(max = 100, message = "邮箱最多 100 个字符") @Email(message = "邮箱格式不正确") String email) {}

    public record PasswordChange(
            @NotBlank(message = "请输入当前密码") @Size(max = 72) String currentPassword,
            @NotBlank(message = "请输入新密码") @Size(max = 72) String newPassword) {}

    public record PhoneCode(
            @NotBlank(message = "请输入当前密码") @Size(max = 72) String currentPassword,
            @NotBlank @Pattern(regexp = MOBILE, message = "请输入有效的中国大陆手机号") String phone) {}

    public record PhoneChange(
            @NotBlank(message = "请输入当前密码") @Size(max = 72) String currentPassword,
            @NotBlank @Pattern(regexp = MOBILE, message = "请输入有效的中国大陆手机号") String phone,
            @NotBlank @Pattern(regexp = "[0-9]{6}", message = "请输入 6 位短信验证码") String code) {}
}
