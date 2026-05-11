package com.warehouse.module.auth.controller;

import com.warehouse.common.Result;
import com.warehouse.module.auth.dto.LoginRequest;
import com.warehouse.module.auth.dto.RegisterRequest;
import com.warehouse.module.auth.service.AuthService;
import com.warehouse.module.auth.vo.LoginVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "认证模块", description = "登录、注册、退出、刷新Token")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "用户登录", description = "三角色统一登录入口，根据role字段区分权限")
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        String clientIp = getClientIp(httpRequest);
        return Result.success(authService.login(request, clientIp));
    }

    @Operation(summary = "用户注册", description = "用户端注册，可携带货代邀请码绑定货代")
    @PostMapping("/register")
    public Result<Void> register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
        return Result.success();
    }

    @Operation(summary = "退出登录", description = "将当前Token加入黑名单")
    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        authService.logout(token);
        return Result.success();
    }

    @Operation(summary = "刷新Token", description = "使用RefreshToken换取新的AccessToken")
    @PostMapping("/refresh")
    public Result<LoginVO> refreshToken(@RequestHeader("Refresh-Token") String refreshToken) {
        return Result.success(authService.refreshToken(refreshToken));
    }

    private String getClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
