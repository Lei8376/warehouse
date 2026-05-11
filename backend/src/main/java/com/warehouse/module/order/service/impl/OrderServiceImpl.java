package com.warehouse.module.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.warehouse.common.BusinessException;
import com.warehouse.common.ErrorCode;
import com.warehouse.module.agent.entity.UserAgentBind;
import com.warehouse.module.agent.mapper.UserAgentBindMapper;
import com.warehouse.module.address.entity.ReceiverAddress;
import com.warehouse.module.address.mapper.ReceiverAddressMapper;
import com.warehouse.module.channel.entity.AgentPriceRule;
import com.warehouse.module.channel.entity.ChannelPriceRule;
import com.warehouse.module.channel.entity.LogisticsChannel;
import com.warehouse.module.channel.mapper.AgentPriceRuleMapper;
import com.warehouse.module.channel.mapper.ChannelPriceRuleMapper;
import com.warehouse.module.channel.mapper.LogisticsChannelMapper;
import com.warehouse.module.order.dto.CreateOrderDTO;
import com.warehouse.module.order.entity.PackOrder;
import com.warehouse.module.order.entity.PackOrderBox;
import com.warehouse.module.order.entity.PackOrderFee;
import com.warehouse.module.order.entity.PackOrderItem;
import com.warehouse.module.order.mapper.PackOrderBoxMapper;
import com.warehouse.module.order.mapper.PackOrderFeeMapper;
import com.warehouse.module.order.mapper.PackOrderItemMapper;
import com.warehouse.module.order.mapper.PackOrderMapper;
import com.warehouse.module.order.service.OrderService;
import com.warehouse.module.order.vo.OrderVO;
import com.warehouse.module.parcel.entity.Parcel;
import com.warehouse.module.parcel.mapper.ParcelMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final PackOrderMapper orderMapper;
    private final PackOrderItemMapper orderItemMapper;
    private final PackOrderBoxMapper orderBoxMapper;
    private final PackOrderFeeMapper orderFeeMapper;
    private final ParcelMapper parcelMapper;
    private final UserAgentBindMapper userAgentBindMapper;
    private final ReceiverAddressMapper receiverAddressMapper;
    private final LogisticsChannelMapper channelMapper;
    private final ChannelPriceRuleMapper channelPriceRuleMapper;
    private final AgentPriceRuleMapper agentPriceRuleMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO createOrder(Long userId, CreateOrderDTO dto) {
        UserAgentBind bind = userAgentBindMapper.findByUserId(userId);

        LogisticsChannel channel = null;
        if (dto.getChannelId() != null) {
            channel = channelMapper.selectById(dto.getChannelId());
            if (channel == null || channel.getStatus() != 1) {
                throw new BusinessException(ErrorCode.CHANNEL_NOT_FOUND);
            }
        }

        // 优先根据 addressId 填充收件信息（避免前端漏传字段导致空值/500）
        if (dto.getAddressId() != null) {
            ReceiverAddress addr = receiverAddressMapper.selectById(dto.getAddressId());
            if (addr == null || Integer.valueOf(1).equals(addr.getDeleted())) {
                throw new BusinessException("地址不存在");
            }
            if (addr.getUserId() == null || !addr.getUserId().equals(userId)) {
                throw new BusinessException("无权使用他人地址");
            }
            dto.setReceiverName(addr.getName());
            String phone = (addr.getMobile() != null && !addr.getMobile().isBlank()) ? addr.getMobile() : addr.getPhone();
            dto.setReceiverPhone(phone);
            dto.setReceiverPostCode(addr.getPostCode());
            dto.setReceiverCountry(addr.getNation());
            dto.setReceiverProvince(addr.getProvince());
            dto.setReceiverCity(addr.getCity());
            dto.setReceiverAddress(addr.getAddress());
            dto.setReceiverPassport(addr.getTaxId());
        } else {
            // 兼容旧前端：不传 addressId 时至少要求关键字段存在
            boolean emptyName = dto.getReceiverName() == null || dto.getReceiverName().isBlank();
            boolean emptyPhone = dto.getReceiverPhone() == null || dto.getReceiverPhone().isBlank();
            boolean emptyAddr = dto.getReceiverAddress() == null || dto.getReceiverAddress().isBlank();
            if (emptyName || emptyPhone || emptyAddr) {
                throw new BusinessException("请先选择收货地址");
            }
        }

        // 校验包裹归属和状态（必须是已入库状态，非异常件）
        List<Parcel> parcels = parcelMapper.selectList(
                new LambdaQueryWrapper<Parcel>()
                        .in(Parcel::getId, dto.getParcelIds())
                        .eq(Parcel::getUserId, userId)
                        .eq(Parcel::getStatus, Parcel.Status.IN_STOCK)
                        .eq(Parcel::getIsAbnormal, 0)
                        .eq(Parcel::getDeleted, 0)
        );
        if (parcels.size() != dto.getParcelIds().size()) {
            throw new BusinessException(ErrorCode.PARCEL_STATUS_ERROR);
        }
        // 防重复下单：包裹已被未取消订单占用则禁止再次提交
        for (Long parcelId : dto.getParcelIds()) {
            Long latestOrderId = orderItemMapper.findLatestOrderIdByParcelId(parcelId);
            if (latestOrderId == null) continue;
            PackOrder latest = orderMapper.selectById(latestOrderId);
            if (latest != null && latest.getDeleted() == 0
                    && latest.getStatus() != PackOrder.Status.CANCELLED
                    && latest.getStatus() != PackOrder.Status.COMPLETED) {
                throw new BusinessException("包裹已被其他订单锁定：" + parcelId);
            }
        }

        // 计算增值服务费（简单定额）
        BigDecimal valueAddedFee = BigDecimal.ZERO;
        if (Boolean.TRUE.equals(dto.getSvcPhoto())) valueAddedFee = valueAddedFee.add(new BigDecimal("2.00"));
        if (Boolean.TRUE.equals(dto.getSvcReinforce())) valueAddedFee = valueAddedFee.add(new BigDecimal("3.00"));
        if (Boolean.TRUE.equals(dto.getSvcRemovePackage())) valueAddedFee = valueAddedFee.add(new BigDecimal("1.00"));

        // 创建订单
        PackOrder order = new PackOrder();
        order.setOrderNo(generateOrderNo());
        order.setSourceType(PackOrder.SourceType.USER_APPLY);
        order.setUserId(userId);
        order.setAgentId(bind != null ? bind.getAgentId() : 0L);
        order.setChannelId(dto.getChannelId());
        order.setReceiverName(dto.getReceiverName());
        order.setReceiverPhone(dto.getReceiverPhone());
        order.setReceiverPassport(dto.getReceiverPassport());
        order.setReceiverPostCode(dto.getReceiverPostCode());
        order.setReceiverCountry(dto.getReceiverCountry());
        String fullAddress = String.format("%s %s %s",
                dto.getReceiverProvince() == null ? "" : dto.getReceiverProvince(),
                dto.getReceiverCity() == null ? "" : dto.getReceiverCity(),
                dto.getReceiverAddress() == null ? "" : dto.getReceiverAddress()).trim();
        order.setReceiverAddress(fullAddress);
        order.setPackageCount(dto.getParcelIds().size());
        order.setBoxCount(0);
        order.setSvcRemovePackage(Boolean.TRUE.equals(dto.getSvcRemovePackage()) ? 1 : 0);
        order.setSvcReinforce(Boolean.TRUE.equals(dto.getSvcReinforce()) ? 1 : 0);
        order.setSvcPhoto(Boolean.TRUE.equals(dto.getSvcPhoto()) ? 1 : 0);
        order.setValueAddedFee(valueAddedFee);
        order.setStatus(PackOrder.Status.PENDING_PICK);
        order.setPayStatus(PackOrder.PayStatus.UNPAID);
        if (dto.getDeclaredValue() != null) {
            order.setQuoteAmount(dto.getDeclaredValue());
        }
        if (dto.getRemark() != null && !dto.getRemark().isBlank()) {
            order.setCustomerRemark(dto.getRemark());
        }
        orderMapper.insert(order);

        // 创建订单包裹明细，更新包裹状态为待拣货
        for (Parcel parcel : parcels) {
            PackOrderItem item = new PackOrderItem();
            item.setOrderId(order.getId());
            item.setParcelId(parcel.getId());
            item.setPickStatus(0);
            item.setPackStatus(0);
            item.setItemWeight(parcel.getReceiveWeight());
            item.setShelfNoSnapshot(parcel.getShelfNo());
            orderItemMapper.insert(item);

            parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                    .eq(Parcel::getId, parcel.getId())
                    .set(Parcel::getStatus, Parcel.Status.PENDING_PICK));
        }

        log.info("用户 {} 创建订单 {} 成功，包裹数：{}", userId, order.getOrderNo(), parcels.size());
        return buildOrderVO(order, dto.getParcelIds(), channel != null ? channel.getName() : null);
    }

    @Override
    public BigDecimal estimateFreight(Long userId, Long channelId, Long parcelId) {
        UserAgentBind bind = userAgentBindMapper.findByUserId(userId);
        if (bind == null) return BigDecimal.ZERO;

        Parcel parcel = parcelMapper.selectById(parcelId);
        if (parcel == null) throw new BusinessException(ErrorCode.PARCEL_NOT_FOUND);

        // 暂用申报价值的 0.1% 做估算（称重后以实际计费快照为准）
        if (parcel.getDeclaredValue() == null) return BigDecimal.ZERO;
        BigDecimal estimated = parcel.getDeclaredValue()
                .multiply(new BigDecimal("0.001"))
                .setScale(2, RoundingMode.HALF_UP);

        // 叠加货代加价（预估）
        AgentPriceRule agentRule = agentPriceRuleMapper.findByAgentAndChannel(bind.getAgentId(), channelId);
        if (agentRule != null && agentRule.getMarkupValue() != null) {
            if ("PERCENT".equals(agentRule.getMarkupType())) {
                estimated = estimated.multiply(BigDecimal.ONE.add(agentRule.getMarkupValue()))
                        .setScale(2, RoundingMode.HALF_UP);
            } else {
                estimated = estimated.add(agentRule.getMarkupValue());
            }
        }
        return estimated;
    }

    @Override
    public OrderVO getOrderDetail(Long orderId, Long userId) {
        PackOrder order = orderMapper.selectById(orderId);
        if (order == null || order.getDeleted() == 1) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (!order.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        List<Long> parcelIds = orderItemMapper.findParcelIdsByOrderId(orderId);
        LogisticsChannel channel = channelMapper.selectById(order.getChannelId());
        return buildOrderVO(order, parcelIds, channel != null ? channel.getName() : "");
    }

    @Override
    public IPage<OrderVO> myOrderList(Long userId, Integer current, Integer size, Integer status) {
        Page<PackOrder> page = new Page<>(current, size);
        LambdaQueryWrapper<PackOrder> wrapper = new LambdaQueryWrapper<PackOrder>()
                .eq(PackOrder::getUserId, userId)
                .eq(status != null, PackOrder::getStatus, status)
                .eq(PackOrder::getDeleted, 0)
                .orderByDesc(PackOrder::getCreatedAt);
        Page<PackOrder> orderPage = orderMapper.selectPage(page, wrapper);

        Page<OrderVO> voPage = new Page<>(orderPage.getCurrent(), orderPage.getSize(), orderPage.getTotal());
        voPage.setRecords(orderPage.getRecords().stream().map(o -> {
            List<Long> parcelIds = orderItemMapper.findParcelIdsByOrderId(o.getId());
            LogisticsChannel channel = channelMapper.selectById(o.getChannelId());
            return buildOrderVO(o, parcelIds, channel != null ? channel.getName() : "");
        }).toList());
        return voPage;
    }

    /**
     * 模拟支付（预留微信支付框架）
     * TODO: 接入微信支付：
     *   1. 调用微信统一下单 API 获取 prepay_id
     *   2. 前端唤起微信支付
     *   3. 微信异步回调 /pay/notify，验签后更新支付状态
     *   防重：以 out_trade_no UNIQUE 约束保障，回调重试时数据库幂等拦截
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void mockPay(Long orderId, Long userId) {
        PackOrder order = orderMapper.selectById(orderId);
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (order.getPayStatus() == PackOrder.PayStatus.PAID) {
            throw new BusinessException(ErrorCode.ORDER_PAY_DUPLICATE);
        }
        orderMapper.update(null, new LambdaUpdateWrapper<PackOrder>()
                .eq(PackOrder::getId, orderId)
                .set(PackOrder::getPayStatus, PackOrder.PayStatus.PAID)
                .set(PackOrder::getPaidAmount, order.getPayableAmount())
                .set(PackOrder::getStatus, PackOrder.Status.PENDING_CONFIRM)
                .set(PackOrder::getPayTime, LocalDateTime.now())
                .set(PackOrder::getPayTransactionId, "MOCK_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16)));
        log.info("订单 {} 模拟支付成功", order.getOrderNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Long orderId, Long userId) {
        PackOrder order = orderMapper.selectById(orderId);
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (order.getStatus() != PackOrder.Status.PENDING_PICK
                && order.getStatus() != PackOrder.Status.PENDING_PACK
                && order.getStatus() != PackOrder.Status.PENDING_QUOTE
                && order.getStatus() != PackOrder.Status.PENDING_PAY) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_ERROR);
        }
        // 按订单阶段处理取消回滚，避免简单粗暴覆盖
        List<Long> parcelIds = orderItemMapper.findParcelIdsByOrderId(orderId);
        if (!parcelIds.isEmpty() && order.getStatus() == PackOrder.Status.PENDING_PICK) {
            parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                    .in(Parcel::getId, parcelIds)
                    .set(Parcel::getStatus, Parcel.Status.IN_STOCK)
                    .set(Parcel::getOutboundType, null)
                    .set(Parcel::getOutboundTime, null)
                    .set(Parcel::getOutboundOperator, null));
        } else if (!parcelIds.isEmpty() && order.getStatus() == PackOrder.Status.PENDING_PACK) {
            // 已拣货下架阶段取消：保留出库痕迹，不强制恢复货位
            parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                    .in(Parcel::getId, parcelIds)
                    .set(Parcel::getStatus, Parcel.Status.OUT_STOCK)
                    .set(Parcel::getInternalRemark, "订单取消后保留已下架状态"));
        } else if (!parcelIds.isEmpty() && (order.getStatus() == PackOrder.Status.PENDING_QUOTE || order.getStatus() == PackOrder.Status.PENDING_PAY)) {
            // 已打包阶段取消：保留已打包状态，清理报价/件包费用
            parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                    .in(Parcel::getId, parcelIds)
                    .set(Parcel::getStatus, Parcel.Status.PACKED));
        }
        orderBoxMapper.delete(new LambdaQueryWrapper<PackOrderBox>().eq(PackOrderBox::getOrderId, orderId));
        orderFeeMapper.delete(new LambdaQueryWrapper<PackOrderFee>().eq(PackOrderFee::getOrderId, orderId));
        orderMapper.update(null, new LambdaUpdateWrapper<PackOrder>()
                .eq(PackOrder::getId, orderId)
                .set(PackOrder::getStatus, PackOrder.Status.CANCELLED)
                .set(PackOrder::getQuoteStatus, 0)
                .set(PackOrder::getBoxCount, 0)
                .set(PackOrder::getPayableAmount, BigDecimal.ZERO)
                .set(PackOrder::getOrderTotalAmount, BigDecimal.ZERO)
                .set(PackOrder::getActualQuoteAmount, BigDecimal.ZERO));
    }

    private OrderVO buildOrderVO(PackOrder order, List<Long> parcelIds, String channelName) {
        OrderVO vo = new OrderVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setUserId(order.getUserId());
        vo.setAgentId(order.getAgentId());
        vo.setChannelId(order.getChannelId());
        vo.setChannelName(channelName);
        vo.setSvcRemovePackage(order.getSvcRemovePackage());
        vo.setSvcReinforce(order.getSvcReinforce());
        vo.setSvcPhoto(order.getSvcPhoto());
        vo.setBillingWeight(order.getBillingWeight());
        vo.setTotalAmount(order.getTotalAmount());
        vo.setStatus(order.getStatus());
        vo.setPayStatus(order.getPayStatus());
        vo.setPayTime(order.getPayTime());
        vo.setCreatedAt(order.getCreatedAt());
        vo.setParcelIds(parcelIds);
        return vo;
    }

    private String generateOrderNo() {
        return "WH" + DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(LocalDateTime.now())
                + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
    }
}
