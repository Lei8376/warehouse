package com.warehouse.module.auth.controller;

import com.warehouse.common.Result;
import com.warehouse.module.auth.dto.LoginRequest;
import com.warehouse.module.auth.dto.RegisterRequest;
import com.warehouse.module.auth.service.AuthService;
import com.warehouse.module.auth.vo.LoginVO;
import com.warehouse.module.user.account.SelfAccountService.Access;
import com.warehouse.security.BrowserSession;
import com.warehouse.security.LoginRateLimiter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@Tag(name = "认证模块", description = "登录、注册、退出、刷新Token")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final BrowserSession browserSession;
    private final LoginRateLimiter limiter;

    @GetMapping("/csrf")
    public Result<String> csrf(CsrfToken token) {
        return Result.success(token.getToken());
    }

    @Operation(summary = "用户登录", description = "三角色统一登录入口，根据role字段区分权限")
    @PostMapping("/login")
    public ResponseEntity<Result<Access>> login(@Valid @RequestBody LoginRequest request,
                                                HttpServletRequest httpRequest, HttpServletResponse response) {
        String clientIp = httpRequest.getRemoteAddr();
        if (!limiter.allows(request.getUsername(), clientIp)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .header("Retry-After", Integer.toString(LoginRateLimiter.WINDOW_SECONDS))
                    .body(Result.fail(429, "登录尝试过多，请稍后再试"));
        }
        LoginVO login = authService.login(request, clientIp);
        authService.logout(browserSession.cookieToken(httpRequest));
        browserSession.start(response, login.getAccessToken());
        return ResponseEntity.ok(Result.success(new Access(login.getUserId(), login.getUsername(),
                login.getRealName(), login.getRole(), login.getModules())));
    }

    @Operation(summary = "用户注册", description = "用户端注册，可携带货代邀请码绑定货代")
    @PostMapping("/register")
    public Result<Void> register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
        return Result.success();
    }

    @Operation(summary = "退出登录", description = "将当前Token加入黑名单")
    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        authService.logout(browserSession.token(request));
        browserSession.clear(response);
        return Result.success();
    }

    @Operation(summary = "刷新Token", description = "使用RefreshToken换取新的AccessToken")
    @PostMapping("/refresh")
    public Result<LoginVO> refreshToken(@RequestHeader("Refresh-Token") String refreshToken) {
        return Result.success(authService.refreshToken(refreshToken));
    }

}
