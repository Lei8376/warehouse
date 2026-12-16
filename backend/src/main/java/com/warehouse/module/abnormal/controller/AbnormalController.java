package com.warehouse.module.abnormal.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.warehouse.common.Result;
import com.warehouse.module.abnormal.dto.CreateAbnormalDTO;
import com.warehouse.module.abnormal.dto.ResolveAbnormalDTO;
import com.warehouse.module.abnormal.service.AbnormalService;
import com.warehouse.module.abnormal.vo.AbnormalTicketVO;
import com.warehouse.security.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "异常件管理", description = "问题件工单创建、处理、查询（含用户查看自己的异常件）")
@RestController
@RequiredArgsConstructor
public class AbnormalController {

    private final AbnormalService abnormalService;

    // ---- 管理员接口 ----

    @Operation(summary = "创建异常件工单（管理员）",
               description = "扫码入库时发现问题件，创建工单并通知用户")
    @PostMapping("/admin/abnormal/create")
    @PreAuthorize("hasAuthority('MODULE_SHIPPING')")
    public Result<AbnormalTicketVO> create(@Valid @RequestBody CreateAbnormalDTO dto) {
        Long operatorId = SecurityUtil.getCurrentUserId();
        return Result.success(abnormalService.create(dto, operatorId));
    }

    @Operation(summary = "处理异常件工单（管理员）",
               description = "根据客户确认的处置方式（重发/放弃/退件）完成工单")
    @PostMapping("/admin/abnormal/resolve")
    @PreAuthorize("hasAuthority('MODULE_SHIPPING')")
    public Result<Void> resolve(@Valid @RequestBody ResolveAbnormalDTO dto) {
        Long operatorId = SecurityUtil.getCurrentUserId();
        abnormalService.resolve(dto, operatorId);
        return Result.success();
    }

    @Operation(summary = "异常件工单列表（管理员）")
    @GetMapping("/admin/abnormal/list")
    @PreAuthorize("hasAuthority('MODULE_SHIPPING')")
    public Result<IPage<AbnormalTicketVO>> adminList(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer current,
            @Parameter(description = "每页大小") @RequestParam(defaultValue = "20") Integer size,
            @Parameter(description = "状态筛选：0=待处理,1=客户确认中,2=已处理,3=已退件,4=已销单")
            @RequestParam(required = false) Integer status,
            @Parameter(description = "关键词（工单号/订单号）")
            @RequestParam(required = false) String keyword) {
        return Result.success(abnormalService.pageList(current, size, status, keyword));
    }

    @Operation(summary = "异常件工单详情（管理员）")
    @GetMapping("/admin/abnormal/{id}")
    @PreAuthorize("hasAuthority('MODULE_SHIPPING')")
    public Result<AbnormalTicketVO> adminDetail(@PathVariable Long id) {
        return Result.success(abnormalService.detail(id));
    }

    // ---- 用户端接口 ----

    @Operation(summary = "我的异常件列表（用户）",
               description = "用户查看属于自己包裹的所有异常工单")
    @GetMapping("/user/abnormal/my")
    @PreAuthorize("hasRole('USER')")
    public Result<IPage<AbnormalTicketVO>> myAbnormal(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size) {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(abnormalService.myList(userId, current, size));
    }

    @Operation(summary = "异常件工单详情（用户）")
    @GetMapping("/user/abnormal/{id}")
    @PreAuthorize("hasRole('USER')")
    public Result<AbnormalTicketVO> userDetail(@PathVariable Long id) {
        return Result.success(abnormalService.detail(id));
    }
}
