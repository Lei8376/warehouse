package com.warehouse.module.order.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.warehouse.module.order.dto.CreateOrderDTO;
import com.warehouse.module.order.vo.OrderVO;

import java.math.BigDecimal;

public interface OrderService {

    OrderVO createOrder(Long userId, CreateOrderDTO dto);

    BigDecimal estimateFreight(Long userId, Long channelId, Long parcelId);

    OrderVO getOrderDetail(Long orderId, Long userId);

    IPage<OrderVO> myOrderList(Long userId, Integer current, Integer size, Integer status);

    /**
     * 模拟支付（预留微信支付框架，当前直接标记为已支付）
     * TODO: 接入微信支付后，此处替换为 JSAPI prepay_id 下单 → 异步回调确认支付
     * 防重校验：payment_record.out_trade_no UNIQUE 约束保障幂等
     */
    void mockPay(Long orderId, Long userId);

    void cancelOrder(Long orderId, Long userId);
}
