package com.warehouse.module.order.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.warehouse.common.Result;
import com.warehouse.module.order.dto.CreateOrderDTO;
import com.warehouse.module.order.service.OrderService;
import com.warehouse.module.order.vo.OrderVO;
import com.warehouse.security.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@Tag(name = "打包订单", description = "多包裹合并下单、预估运费、支付、取消")
@RestController
@RequestMapping("/user/order")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('USER', 'AGENT', 'ADMIN')")
public class OrderController {

    private final OrderService orderService;

    @Operation(summary = "创建打包订单", description = "多包裹合并，选择渠道和增值服务")
    @PostMapping("/create")
    public Result<OrderVO> createOrder(@Valid @RequestBody CreateOrderDTO dto) {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(orderService.createOrder(userId, dto));
    }

    @Operation(summary = "预估运费", description = "下单前预估运费参考（实际以称重快照为准）")
    @GetMapping("/estimate")
    public Result<BigDecimal> estimateFreight(
            @Parameter(description = "渠道ID") @RequestParam Long channelId,
            @Parameter(description = "包裹ID") @RequestParam Long parcelId) {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(orderService.estimateFreight(userId, channelId, parcelId));
    }

    @Operation(summary = "订单详情")
    @GetMapping("/{orderId}")
    public Result<OrderVO> detail(@PathVariable Long orderId) {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(orderService.getOrderDetail(orderId, userId));
    }

    @Operation(summary = "我的订单列表")
    @GetMapping("/list")
    public Result<IPage<OrderVO>> myList(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Integer status) {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(orderService.myOrderList(userId, current, size, status));
    }

    @Operation(summary = "支付订单（预留框架）",
            description = "当前为模拟支付，后期接入微信支付后此接口替换为统一下单获取prepay_id")
    @PostMapping("/{orderId}/pay")
    public Result<Void> pay(@PathVariable Long orderId) {
        Long userId = SecurityUtil.getCurrentUserId();
        orderService.mockPay(orderId, userId);
        return Result.success();
    }

    @Operation(summary = "取消订单", description = "仅待支付订单可取消，取消后包裹恢复为已入库状态")
    @PostMapping("/{orderId}/cancel")
    public Result<Void> cancel(@PathVariable Long orderId) {
        Long userId = SecurityUtil.getCurrentUserId();
        orderService.cancelOrder(orderId, userId);
        return Result.success();
    }
}
