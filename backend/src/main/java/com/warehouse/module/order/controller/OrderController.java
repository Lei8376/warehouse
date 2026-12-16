package com.warehouse.module.order.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.warehouse.common.Result;
import com.warehouse.module.order.dto.CreateOrderDTO;
import com.warehouse.module.order.service.OrderService;
import com.warehouse.module.order.vo.OrderVO;
import com.warehouse.security.SecurityUtil;
import com.warehouse.module.payment.WechatPaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.warehouse.module.cancellation.ParcelCancellationService;
import java.math.BigDecimal;
import java.util.List;

@Tag(name = "打包订单", description = "多包裹合并下单、预估运费、支付、取消")
@RestController
@RequestMapping("/user/order")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('USER', 'AGENT', 'ADMIN')")
public class OrderController {

    private final OrderService orderService;
    private final ParcelCancellationService cancellations;
    private final WechatPaymentService wechatPayments;

    @Operation(summary = "创建打包订单", description = "多包裹合并，选择渠道和增值服务")
    @PostMapping("/create")
    public Result<OrderVO> createOrder(@Valid @RequestBody CreateOrderDTO dto) {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(orderService.createOrder(userId, dto));
    }

    @GetMapping("/shipping-options")
    public Result<List<OrderService.ShippingOption>> shippingOptions(@RequestParam String country) {
        return Result.success(orderService.shippingOptions(country, false));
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
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String stage) {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(orderService.myOrderList(userId, current, size, status, stage));
    }

    @GetMapping("/wechat-pay-enabled")
    public Result<Boolean> wechatPayEnabled() {
        return Result.success(wechatPayments.isEnabled());
    }

    @PostMapping("/{orderId}/pay")
    public Result<WechatPaymentService.Checkout> pay(@PathVariable Long orderId) {
        return Result.success(wechatPayments.start(orderId, SecurityUtil.getCurrentUserId()));
    }

    @PostMapping("/{orderId}/pay/refresh")
    public Result<Boolean> refreshPayment(@PathVariable Long orderId) {
        return Result.success(wechatPayments.refresh(orderId, SecurityUtil.getCurrentUserId()));
    }

    @PostMapping("/{orderId}/pay/close")
    public Result<Boolean> closePayment(@PathVariable Long orderId) {
        return Result.success(wechatPayments.closeCheckout(orderId, SecurityUtil.getCurrentUserId()));
    }

    @Operation(summary = "取消订单", description = "已进入承运商建单流程的订单由仓库核销面单后处理取消")
    @PostMapping("/{orderId}/cancel")
    public Result<Void> cancel(@PathVariable Long orderId, @RequestBody ParcelCancellationService.Cancellation request) {
        Long userId = SecurityUtil.getCurrentUserId();
        cancellations.cancel(orderId, userId, request);
        return Result.success();
    }
}
