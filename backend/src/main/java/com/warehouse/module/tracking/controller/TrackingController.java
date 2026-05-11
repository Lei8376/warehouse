package com.warehouse.module.tracking.controller;

import com.warehouse.common.Result;
import com.warehouse.module.tracking.service.TrackingService;
import com.warehouse.module.tracking.vo.TrackingVO;
import com.warehouse.security.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "物流轨迹", description = "查询并同步货满舱物流轨迹信息")
@RestController
@RequiredArgsConstructor
public class TrackingController {

    private final TrackingService trackingService;

    // ---- 用户端 ----

    @Operation(summary = "查询订单物流轨迹（用户）",
               description = "返回本地缓存轨迹，如需最新数据请调用 /sync 接口")
    @GetMapping("/user/tracking/{orderId}")
    @PreAuthorize("hasRole('USER')")
    public Result<TrackingVO> userQuery(@PathVariable Long orderId) {
        return Result.success(trackingService.queryByOrderId(orderId));
    }

    @Operation(summary = "主动同步并返回最新轨迹（用户）",
               description = "实时调用货满舱 QueryOrderTracking 接口，同步后返回最新轨迹")
    @PostMapping("/user/tracking/{orderId}/sync")
    @PreAuthorize("hasRole('USER')")
    public Result<TrackingVO> userSync(@PathVariable Long orderId) {
        return Result.success(trackingService.syncByOrderId(orderId));
    }

    @Operation(summary = "我的所有已发货订单轨迹摘要（用户）",
               description = "返回每个已发货订单的最新一条轨迹，用于首页概览展示")
    @GetMapping("/user/tracking/my/summary")
    @PreAuthorize("hasRole('USER')")
    public Result<List<TrackingVO>> mySummary() {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(trackingService.myTrackingSummary(userId));
    }

    // ---- 管理员端 ----

    @Operation(summary = "查询订单物流轨迹（管理员）")
    @GetMapping("/admin/tracking/{orderId}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<TrackingVO> adminQuery(@PathVariable Long orderId) {
        return Result.success(trackingService.queryByOrderId(orderId));
    }

    @Operation(summary = "主动同步订单轨迹（管理员）")
    @PostMapping("/admin/tracking/{orderId}/sync")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<TrackingVO> adminSync(@PathVariable Long orderId) {
        return Result.success(trackingService.syncByOrderId(orderId));
    }

    @Operation(summary = "手动触发全量轨迹批量同步（管理员）",
               description = "正常情况下每6小时自动同步，此接口用于临时手动触发")
    @PostMapping("/admin/tracking/batch-sync")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> batchSync() {
        trackingService.batchSync();
        return Result.success();
    }
}
