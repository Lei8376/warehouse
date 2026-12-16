package com.warehouse.module.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.warehouse.common.BusinessException;
import com.warehouse.integration.provider.HuoMcLogisticsProvider;
import com.warehouse.common.ErrorCode;
import com.warehouse.module.address.entity.ReceiverAddress;
import com.warehouse.module.payment.WechatPaymentService;
import com.warehouse.module.address.mapper.ReceiverAddressMapper;
import com.warehouse.module.address.service.RecipientPhone;
import com.warehouse.module.agent.entity.UserAgentBind;
import com.warehouse.module.agent.mapper.UserAgentBindMapper;
import com.warehouse.module.channel.entity.AgentPriceRule;
import com.warehouse.module.channel.entity.ChannelPriceRule;
import com.warehouse.module.channel.entity.LogisticsChannel;
import com.warehouse.module.channel.mapper.AgentPriceRuleMapper;
import com.warehouse.module.channel.mapper.ChannelPriceRuleMapper;
import com.warehouse.module.channel.mapper.LogisticsChannelMapper;
import com.warehouse.module.order.dto.CreateOrderDTO;
import com.warehouse.module.order.dto.CustomerShippingDeclaration;
import jakarta.validation.Validator;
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
import com.warehouse.module.shipment.mapper.ShipmentMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final PackOrderMapper orderMapper;
    private final ShipmentMapper shipmentMapper;
    private final ReceiverAddressMapper addressMapper;
    private final WechatPaymentService wechatPayments;
    private final PackOrderItemMapper orderItemMapper;
    private final PackOrderBoxMapper orderBoxMapper;
    private final PackOrderFeeMapper orderFeeMapper;
    private final ParcelMapper parcelMapper;
    private final UserAgentBindMapper userAgentBindMapper;
    private final LogisticsChannelMapper channelMapper;
    private final ChannelPriceRuleMapper channelPriceRuleMapper;
    private final AgentPriceRuleMapper agentPriceRuleMapper;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    @Override
    public List<ShippingOption> shippingOptions(String country, boolean admin) {
        String countryCode = country.strip().toUpperCase(Locale.ROOT);
        if (!countryCode.matches("[A-Z]{2}")) throw new BusinessException("请选择有效的目的国家或地区");
        return channelMapper.selectList(new LambdaQueryWrapper<LogisticsChannel>()
                        .select(LogisticsChannel::getId, LogisticsChannel::getName, LogisticsChannel::getStatus,
                                LogisticsChannel::getProviderType, LogisticsChannel::getHuomcProductCode, LogisticsChannel::getSupportedNations,
                                LogisticsChannel::getTransitDays, LogisticsChannel::getDescription, LogisticsChannel::getRestrictedFlags,
                                LogisticsChannel::getRequiredFields, LogisticsChannel::getWarehouseCodes)
                        .eq(LogisticsChannel::getArchived, 0)
                        .eq(!admin, LogisticsChannel::getCustomerVisible, 1)
                        .eq(LogisticsChannel::getStatus, 1)
                        .eq(LogisticsChannel::getProviderType, LogisticsChannel.ProviderType.HUOMC)
                        .orderByAsc(LogisticsChannel::getSortOrder).orderByAsc(LogisticsChannel::getName)).stream()
                .filter(channel -> isCustomerChannel(channel, countryCode))
                .map(channel -> new ShippingOption(channel.getId(), channel.getName(), channel.getTransitDays(), channel.getDescription(),
                        channel.getRestrictedFlags(), channel.getRequiredFields(), channel.getWarehouseCodes()))
                .toList();
    }

    private boolean isCustomerChannel(LogisticsChannel channel, String countryCode) {
        return channel != null && Integer.valueOf(1).equals(channel.getStatus())
                && LogisticsChannel.ProviderType.HUOMC.equals(channel.getProviderType())
                && StringUtils.hasText(channel.getHuomcProductCode()) && channel.getHuomcProductCode().length() <= 30
                && HuoMcLogisticsProvider.supportsCountry(channel, countryCode);
    }

    private void validateCustomerDeclaration(CreateOrderDTO dto) {
        CustomerShippingDeclaration declaration = dto.getDeclaration();
        if (declaration == null) throw new BusinessException("请逐个填写包裹的商品申报");
        var violations = validator.validate(declaration);
        if (!violations.isEmpty()) {
            var violation = violations.iterator().next();
            throw new BusinessException(violation.getMessage() + "（" + violation.getPropertyPath() + "）");
        }
        var declaredIds = declaration.parcels().stream().map(CustomerShippingDeclaration.ParcelDeclaration::parcelId).toList();
        if (declaredIds.size() != dto.getParcelIds().size() || !new HashSet<>(declaredIds).equals(new HashSet<>(dto.getParcelIds()))) {
            throw new BusinessException("请为每个已选包裹各填写一组申报");
        }
        var items = declaration.parcels().stream().flatMap(parcel -> parcel.items().stream()).toList();
        if (items.size() > 200) throw new BusinessException("一次申请最多填写 200 项商品申报");
        if (items.stream().anyMatch(item -> item.totalPrice().precision() - item.totalPrice().scale() > 9)) {
            throw new BusinessException("商品申报总价超出货满舱字段允许范围");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO createOrder(Long userId, CreateOrderDTO dto) {
        return createOrder(userId, dto, PackOrder.SourceType.USER_APPLY, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO createAdminOrder(Long userId, String warehouseCode, CreateOrderDTO dto) {
        String source = dto.getParcelIds().size() > 1
                ? PackOrder.SourceType.ADMIN_BATCH_PICK : PackOrder.SourceType.ADMIN_APPLY;
        return createOrder(userId, dto, source, warehouseCode);
    }

    private OrderVO createOrder(Long userId, CreateOrderDTO dto, String sourceType, String warehouseCode) {
        if (new HashSet<>(dto.getParcelIds()).size() != dto.getParcelIds().size()) {
            throw new BusinessException("同一个包裹不能重复加入集运申请");
        }
        ReceiverAddress receiver = loadReceiver(userId, dto.getAddressId());
        UserAgentBind bind = userAgentBindMapper.findByUserId(userId);

        LogisticsChannel channel = null;
        if (dto.getChannelId() != null) {
            channel = channelMapper.selectById(dto.getChannelId());
            if (channel == null || channel.getStatus() != 1) {
                throw new BusinessException(ErrorCode.CHANNEL_NOT_FOUND);
            }
        }

        boolean customerApplication = PackOrder.SourceType.USER_APPLY.equals(sourceType);
        if (!isCustomerChannel(channel, receiver.getNation().strip().toUpperCase(Locale.ROOT))) {
            throw new BusinessException("请选择适用于当前收件国家或地区的运输方式");
        }
        validateCustomerDeclaration(dto);

        // 校验包裹归属和状态（必须是已入库状态，非异常件）
        List<Parcel> parcels = parcelMapper.selectList(
                new LambdaQueryWrapper<Parcel>()
                        .in(Parcel::getId, dto.getParcelIds())
                        .eq(Parcel::getUserId, userId)
                        .eq(Parcel::getStatus, Parcel.Status.IN_STOCK)
                        .eq(Parcel::getIsAbnormal, 0)
                        .eq(Parcel::getDeleted, 0)
                        .orderByAsc(Parcel::getId)
        );
        if (parcels.size() != dto.getParcelIds().size()) {
            throw new BusinessException(ErrorCode.PARCEL_STATUS_ERROR);
        }
        if (customerApplication) {
            warehouseCode = parcels.getFirst().getWarehouseCode();
            String selectedWarehouse = warehouseCode;
            if (parcels.stream().anyMatch(parcel -> !Objects.equals(selectedWarehouse, parcel.getWarehouseCode()))) {
                throw new BusinessException("请按仓库分别提交集运申请");
            }
        }
        if (Integer.valueOf(1).equals(channel.getArchived()) || (customerApplication && Integer.valueOf(0).equals(channel.getCustomerVisible())))
            throw new BusinessException("该线路已变更，请重新选择");
        if (StringUtils.hasText(channel.getWarehouseCodes()) && !java.util.Arrays.asList(channel.getWarehouseCodes().split(",")).contains(warehouseCode))
            throw new BusinessException("该线路不适用于当前仓库");
        var blocked = java.util.Arrays.asList(java.util.Objects.toString(channel.getRestrictedFlags(), "").split(","));
        var required = java.util.Arrays.asList(java.util.Objects.toString(channel.getRequiredFields(), "").split(","));
        for (var parcel : dto.getDeclaration().parcels()) for (var item : parcel.items()) {
            if (blocked.contains("isBattery") && Boolean.TRUE.equals(item.isBattery())
                    || blocked.contains("isMagnet") && Boolean.TRUE.equals(item.isMagnet())
                    || blocked.contains("isPowder") && Boolean.TRUE.equals(item.isPowder())
                    || blocked.contains("isLiquid") && Boolean.TRUE.equals(item.isLiquid()))
                throw new BusinessException(item.cnName()+" 不符合线路运输限制");
            if (required.contains("material") && !StringUtils.hasText(item.material())
                    || required.contains("usage") && !StringUtils.hasText(item.usage())
                    || required.contains("brand") && !StringUtils.hasText(item.brand())
                    || required.contains("hsCode") && !StringUtils.hasText(item.hsCode()))
                throw new BusinessException("请补充 "+item.cnName()+" 的线路必填申报信息");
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
        order.setSourceType(sourceType);
        order.setWarehouseCode(warehouseCode);
        order.setUserId(userId);
        order.setAgentId(bind != null ? bind.getAgentId() : 0L);
        order.setChannelId(dto.getChannelId());
        order.setCustomerShippingDeclaration(dto.getDeclaration().write(objectMapper));
        order.setReceiverAddressId(receiver.getId());
        order.setReceiverName(receiver.getName().strip());
        order.setReceiverPhone(receiverPhone(receiver));
        order.setReceiverPostCode(trimAddressPart(receiver.getPostCode()));
        order.setReceiverCountry(receiver.getNation().strip().toUpperCase(Locale.ROOT));
        order.setReceiverProvince(trimAddressPart(receiver.getProvince()));
        order.setReceiverCity(trimAddressPart(receiver.getCity()));
        order.setReceiverDistrict(trimAddressPart(receiver.getCounty()));
        order.setReceiverAddress(receiver.getAddress().strip());
        order.setPackageCount(dto.getParcelIds().size());
        order.setBoxCount(0);
        order.setSvcRemovePackage(Boolean.TRUE.equals(dto.getSvcRemovePackage()) ? 1 : 0);
        order.setSvcReinforce(Boolean.TRUE.equals(dto.getSvcReinforce()) ? 1 : 0);
        order.setSvcPhoto(Boolean.TRUE.equals(dto.getSvcPhoto()) ? 1 : 0);
        order.setValueAddedFee(valueAddedFee);
        order.setStatus(PackOrder.Status.PENDING_PICK);
        order.setPayStatus(PackOrder.PayStatus.UNPAID);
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

            int occupied = parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                    .eq(Parcel::getId, parcel.getId())
                    .eq(Parcel::getUserId, userId)
                    .eq(Parcel::getStatus, Parcel.Status.IN_STOCK)
                    .eq(Parcel::getIsAbnormal, 0)
                    .set(Parcel::getStatus, Parcel.Status.PENDING_PICK));
            if (occupied != 1) {
                throw new BusinessException("包裹状态已变化，请刷新包裹列表后重新申请");
            }
        }

        log.info("用户 {} 创建订单 {} 成功，包裹数：{}", userId, order.getOrderNo(), parcels.size());
        return buildOrderVO(order, dto.getParcelIds(), channel != null ? channel.getName() : null);
    }

    private ReceiverAddress loadReceiver(Long userId, Long addressId) {
        if (addressId == null) throw new BusinessException("请选择本次集运收件地址");
        ReceiverAddress address = addressMapper.selectById(addressId);
        if (address == null || !userId.equals(address.getUserId())) {
            throw new BusinessException("收件地址不存在，请重新选择");
        }
        if (!validAddressPart(address.getName(), 100) || !validAddressPart(receiverPhone(address), 30)
                || address.getNation() == null || !address.getNation().strip().matches("[A-Za-z]{2}")
                || !validAddressPart(address.getAddress(), 200)
                || !fitsAddressPart(address.getPostCode(), 20)) {
            throw new BusinessException("收件地址资料不完整或超出面单长度，请核对姓名、电话、两位国家码、详细地址和邮编");
        }
        return address;
    }

    private String receiverPhone(ReceiverAddress address) {
        String mobile = RecipientPhone.normalize(address.getMobile());
        return mobile != null ? mobile : RecipientPhone.normalize(address.getPhone());
    }

    private boolean validAddressPart(String value, int length) {
        return StringUtils.hasText(value) && fitsAddressPart(value, length);
    }

    private boolean fitsAddressPart(String value, int length) {
        return value == null || value.strip().length() <= length;
    }

    private String trimAddressPart(String value) {
        return StringUtils.hasText(value) ? value.strip() : null;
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
        OrderVO detail = buildOrderVO(order, parcelIds, channel != null ? channel.getName() : "");
        detail.setParcelTrackingNos(parcelIds.isEmpty() ? List.of() : parcelMapper.selectList(
                new LambdaQueryWrapper<Parcel>().select(Parcel::getTrackingNo)
                        .in(Parcel::getId, parcelIds).eq(Parcel::getUserId, userId))
                .stream().map(Parcel::getTrackingNo).toList());
        if (order.getStatus() == PackOrder.Status.SHIPPED || order.getStatus() == PackOrder.Status.COMPLETED) {
            var shipment = shipmentMapper.findLatestByOrderId(orderId);
            if (shipment != null) {
                detail.setInternationalNo(shipment.getInternationalNo());
                detail.setShippingBoxes(orderBoxMapper.findTrackingByOrderId(orderId));
                detail.setCarrier(shipment.getCarrier());
            }
        }
        return detail;
    }

    @Override
    public IPage<OrderVO> myOrderList(Long userId, Integer current, Integer size, Integer status, String stage) {
        Page<PackOrder> page = new Page<>(current, size);
        LambdaQueryWrapper<PackOrder> wrapper = new LambdaQueryWrapper<PackOrder>()
                .eq(PackOrder::getUserId, userId)
                .eq(status != null, PackOrder::getStatus, status)
                .eq(PackOrder::getDeleted, 0)
                .orderByDesc(PackOrder::getCreatedAt);
        if (StringUtils.hasText(stage)) {
            List<Integer> statuses = switch (stage) {
                case "warehouse" -> List.of(PackOrder.Status.PENDING_PICK, PackOrder.Status.PENDING_PACK, PackOrder.Status.PENDING_QUOTE);
                case "payment" -> List.of(PackOrder.Status.PENDING_PAY, PackOrder.Status.PENDING_CONFIRM);
                case "shipping" -> List.of(PackOrder.Status.PENDING_SHIP);
                case "transit" -> List.of(PackOrder.Status.SHIPPED);
                case "closed" -> List.of(PackOrder.Status.COMPLETED, PackOrder.Status.OUTBOUND, PackOrder.Status.CANCELLED,
                        PackOrder.Status.REFUNDING, PackOrder.Status.REFUNDED);
                default -> throw new BusinessException("无效的订单筛选条件");
            };
            wrapper.in(PackOrder::getStatus, statuses);
        }
        Page<PackOrder> orderPage = orderMapper.selectPage(page, wrapper);

        Page<OrderVO> voPage = new Page<>(orderPage.getCurrent(), orderPage.getSize(), orderPage.getTotal());
        voPage.setRecords(orderPage.getRecords().stream().map(o -> {
            List<Long> parcelIds = orderItemMapper.findParcelIdsByOrderId(o.getId());
            LogisticsChannel channel = channelMapper.selectById(o.getChannelId());
            return buildOrderVO(o, parcelIds, channel != null ? channel.getName() : "");
        }).toList());
        return voPage;
    }

    private OrderVO buildOrderVO(PackOrder order, List<Long> parcelIds, String channelName) {
        OrderVO vo = new OrderVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setUserId(order.getUserId());
        vo.setAgentId(order.getAgentId());
        vo.setChannelId(order.getChannelId());
        vo.setChannelName(channelName);
        vo.setReceiverName(order.getReceiverName());
        vo.setReceiverPhone(order.getReceiverPhone());
        vo.setReceiverAddressLabel(Stream.of(order.getReceiverCountry(), order.getReceiverProvince(),
                        order.getReceiverCity(), order.getReceiverDistrict(), order.getReceiverAddress(), order.getReceiverPostCode())
                .filter(StringUtils::hasText)
                .collect(Collectors.joining(" · ")));
        vo.setSvcRemovePackage(order.getSvcRemovePackage());
        vo.setSvcReinforce(order.getSvcReinforce());
        vo.setSvcPhoto(order.getSvcPhoto());
        vo.setBillingWeight(order.getBillingWeight());
        vo.setTotalAmount(order.getTotalAmount());
        vo.setPayableAmount(order.getPayableAmount());
        vo.setPaidAmount(order.getStatus() != PackOrder.Status.PENDING_CONFIRM ? order.getPaidAmount() : null);
        vo.setBoxCount(order.getBoxCount());
        vo.setStatus(order.getStatus());
        vo.setWarehouseCancellationRequired(Integer.valueOf(PackOrder.PayStatus.PAID).equals(order.getPayStatus()));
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
