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
import java.util.Map;
import java.util.ArrayList;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.StringUtils;

@Tag(name = "物流轨迹", description = "查询并同步货满舱物流轨迹信息")
@RestController
@RequiredArgsConstructor
public class TrackingController {

    private final TrackingService trackingService;

    private final JdbcTemplate jdbc;

    @GetMapping("/admin/tracking/orders")
    @PreAuthorize("hasAuthority('MODULE_SHIPPING')")
    public Result<Map<String,Object>> trackingOrders(@RequestParam(defaultValue="1") int current,
            @RequestParam(defaultValue="20") int size, @RequestParam(required=false) String keyword,
            @RequestParam(required=false) String trackStatus) {
        String from = """
                FROM pack_order o
                JOIN shipment s ON s.id=(SELECT MAX(s2.id) FROM shipment s2 WHERE s2.order_id=o.id)
                LEFT JOIN sys_user u ON u.id=o.user_id
                LEFT JOIN shipment_track t ON t.id=(SELECT t2.id FROM shipment_track t2 WHERE t2.order_id=o.id
                    ORDER BY t2.track_time DESC,t2.id DESC LIMIT 1)
                WHERE o.deleted=0 AND o.status IN (60,70,80)
                """;
        List<Object> args = new ArrayList<>();
        if (StringUtils.hasText(keyword)) {
            from += """
                     AND (INSTR(o.order_no,?) OR INSTR(s.international_no,?) OR INSTR(s.provider_waybill_no,?)
                       OR INSTR(s.channel_waybill_no,?) OR INSTR(s.huomc_waybill_no,?)
                       OR EXISTS (SELECT 1 FROM pack_order_box b WHERE b.order_id=o.id AND INSTR(b.carrier_track_no,?)))
                    """;
            args.addAll(java.util.Collections.nCopies(6, keyword.strip()));
        }
        if (StringUtils.hasText(trackStatus)) {
            from += " AND (CASE WHEN o.status=60 THEN 'NOT_SHIPPED' ELSE t.track_status_code END)=?";
            args.add(trackStatus);
        }
        long total = jdbc.queryForObject("SELECT COUNT(*) " + from, Long.class, args.toArray());
        int limit = Math.clamp(size, 1, 100);
        args.add(limit);
        args.add((Math.max(1L,current)-1)*limit);
        String select = """
                SELECT o.id, o.order_no AS orderNo, o.actual_weight AS actualWeight, o.billing_weight AS billingWeight,
                  COALESCE(NULLIF(u.real_name,''),u.username) username, s.carrier, s.international_no AS internationalNo,
                  s.provider_waybill_no AS providerWaybillNo, s.shipper_hawb_code AS shipperHawbCode,
                  s.track_synced_at AS trackSyncedAt, t.track_time AS trackTime,t.track_content AS trackContent,
                  CASE WHEN o.status=60 THEN '未发运' ELSE t.track_status END AS trackStatus,
                  CASE WHEN o.status=60 THEN 'NOT_SHIPPED' ELSE t.track_status_code END AS trackStatusCode
                """;
        var records = jdbc.queryForList(select + from + " ORDER BY o.id DESC LIMIT ? OFFSET ?", args.toArray());
        return Result.success(Map.of("total",total,"records",records));
    }

    // ---- 用户端 ----

    @Operation(summary = "查询订单物流轨迹（用户）",
               description = "返回本地缓存轨迹，如需最新数据请调用 /sync 接口")
    @GetMapping("/user/tracking/{orderId}")
    @PreAuthorize("hasAnyRole('USER', 'AGENT', 'ADMIN')")
    public Result<TrackingVO> userQuery(@PathVariable Long orderId) {
        return Result.success(trackingService.queryForUser(orderId, SecurityUtil.getCurrentUserId()));
    }

    @Operation(summary = "主动同步并返回最新轨迹（用户）",
               description = "实时调用货满舱 QueryOrderTracking 接口，同步后返回最新轨迹")
    @PostMapping("/user/tracking/{orderId}/sync")
    @PreAuthorize("hasAnyRole('USER', 'AGENT', 'ADMIN')")
    public Result<TrackingVO> userSync(@PathVariable Long orderId) {
        return Result.success(trackingService.syncForUser(orderId, SecurityUtil.getCurrentUserId()));
    }

    @Operation(summary = "我的所有已发货订单轨迹摘要（用户）",
               description = "返回每个已发货订单的最新一条轨迹，用于首页概览展示")
    @GetMapping("/user/tracking/my/summary")
    @PreAuthorize("hasAnyRole('USER', 'AGENT', 'ADMIN')")
    public Result<List<TrackingVO>> mySummary() {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(trackingService.myTrackingSummary(userId));
    }

    // ---- 管理员端 ----

    @Operation(summary = "查询订单物流轨迹（管理员）")
    @GetMapping("/admin/tracking/{orderId}")
    @PreAuthorize("hasAuthority('MODULE_SHIPPING')")
    public Result<TrackingVO> adminQuery(@PathVariable Long orderId) {
        return Result.success(trackingService.queryByOrderId(orderId));
    }

    @Operation(summary = "主动同步订单轨迹（管理员）")
    @PostMapping("/admin/tracking/{orderId}/sync")
    @PreAuthorize("hasAuthority('MODULE_SHIPPING')")
    public Result<TrackingVO> adminSync(@PathVariable Long orderId) {
        return Result.success(trackingService.syncByOrderId(orderId));
    }

    @Operation(summary = "手动触发全量轨迹批量同步（管理员）",
               description = "正常情况下每6小时自动同步，此接口用于临时手动触发")
    @PostMapping("/admin/tracking/batch-sync")
    @PreAuthorize("hasAuthority('MODULE_SHIPPING')")
    public Result<Void> batchSync() {
        trackingService.batchSync();
        return Result.success();
    }
}
