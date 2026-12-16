package com.warehouse.module.order.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.warehouse.module.order.dto.CreateOrderDTO;
import com.warehouse.module.order.vo.OrderVO;

import java.math.BigDecimal;
import java.util.List;

public interface OrderService {

    OrderVO createOrder(Long userId, CreateOrderDTO dto);

    record ShippingOption(Long id, String name, String transitDays, String description,
                          String restrictedFlags, String requiredFields, String warehouseCodes) {}

    List<ShippingOption> shippingOptions(String country, boolean admin);

    OrderVO createAdminOrder(Long userId, String warehouseCode, CreateOrderDTO dto);

    BigDecimal estimateFreight(Long userId, Long channelId, Long parcelId);

    OrderVO getOrderDetail(Long orderId, Long userId);

    IPage<OrderVO> myOrderList(Long userId, Integer current, Integer size, Integer status, String stage);


}
