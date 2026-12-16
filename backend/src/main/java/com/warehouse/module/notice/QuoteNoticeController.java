package com.warehouse.module.notice;

import com.warehouse.common.Result;
import com.warehouse.security.SecurityUtil;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/user/notifications")
public class QuoteNoticeController {
    private final QuoteNoticeService notices;

    @GetMapping
    public Result<QuoteNoticeService.Inbox> inbox(@RequestParam(defaultValue = "9223372036854775807") long before) {
        return Result.success(notices.inbox(SecurityUtil.getCurrentUserId(), before));
    }

    @GetMapping("/unread")
    public Result<Long> unread() {
        return Result.success(notices.unread(SecurityUtil.getCurrentUserId()));
    }

    @PostMapping("/{id}/read")
    public Result<Void> markRead(@PathVariable long id) {
        notices.markRead(SecurityUtil.getCurrentUserId(), id);
        return Result.success();
    }

    @GetMapping("/wechat")
    public Result<QuoteNoticeService.Binding> binding() {
        return Result.success(notices.binding(SecurityUtil.getCurrentUserId()));
    }

    @PostMapping("/wechat/start")
    public Result<String> beginBinding() {
        return Result.success(notices.beginBinding(SecurityUtil.getCurrentUserId()));
    }

    @PostMapping("/wechat/bind")
    public Result<Void> finishBinding(@Valid @RequestBody Authorization authorization) {
        notices.finishBinding(SecurityUtil.getCurrentUserId(), authorization.code(), authorization.state());
        return Result.success();
    }

    public record Authorization(@NotBlank @Size(max = 256) String code, @NotBlank @Size(max = 64) String state) {}
}
