package com.warehouse.module.wms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.warehouse.common.BusinessException;
import com.warehouse.common.ErrorCode;
import com.warehouse.integration.chinapost.ChinaPostApiService;
import com.warehouse.integration.chinapost.ChinaPostOrderRequest;
import com.warehouse.integration.provider.LogisticsProvider;
import com.warehouse.integration.provider.HuoMcLogisticsProvider;
import com.warehouse.integration.provider.LogisticsProviderFactory;
import com.warehouse.integration.provider.ShipmentResult;
import com.warehouse.module.agent.entity.Agent;
import com.warehouse.module.agent.mapper.AgentMapper;
import com.warehouse.module.channel.entity.AgentPriceRule;
import com.warehouse.module.channel.entity.ChannelPriceRule;
import com.warehouse.module.channel.entity.LogisticsChannel;
import com.warehouse.module.channel.mapper.AgentPriceRuleMapper;
import com.warehouse.module.channel.mapper.ChannelPriceRuleMapper;
import com.warehouse.module.channel.mapper.LogisticsChannelMapper;
import com.warehouse.module.order.entity.PackOrder;
import com.warehouse.module.order.entity.PackOrderBox;
import com.warehouse.module.order.mapper.PackOrderBoxMapper;
import com.warehouse.module.order.entity.PackOrderItem;
import com.warehouse.module.order.mapper.PackOrderItemMapper;
import com.warehouse.module.order.mapper.PackOrderMapper;
import com.warehouse.module.parcel.entity.Parcel;
import com.warehouse.module.parcel.entity.ParcelItem;
import com.warehouse.module.parcel.mapper.ParcelItemMapper;
import com.warehouse.module.parcel.mapper.ParcelMapper;
import com.warehouse.module.parcel.vo.ParcelVO;
import com.warehouse.module.shipment.entity.Shipment;
import com.warehouse.module.shipment.mapper.ShipmentMapper;
import com.warehouse.module.user.entity.SysUser;
import com.warehouse.module.user.mapper.SysUserMapper;
import com.warehouse.module.wms.dto.AssignShipmentRequest;
import com.warehouse.module.wms.dto.ScanInStockRequest;
import com.warehouse.module.wms.dto.WeighPackRequest;
import com.warehouse.module.wms.service.WmsService;
import com.warehouse.module.wms.vo.ScanResultVO;
import com.warehouse.module.wms.vo.WeighResultVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class WmsServiceImpl implements WmsService {

    private static final BigDecimal VALUE_ADDED_PHOTO_FEE = new BigDecimal("2.00");
    private static final BigDecimal VALUE_ADDED_REINFORCE_FEE = new BigDecimal("3.00");
    private static final BigDecimal VALUE_ADDED_REMOVE_PACKAGE_FEE = new BigDecimal("1.00");

    private final org.springframework.jdbc.core.JdbcTemplate historyJdbc;
    private final ParcelMapper parcelMapper;
    private final ParcelItemMapper parcelItemMapper;
    private final SysUserMapper sysUserMapper;
    private final AgentMapper agentMapper;
    private final PackOrderMapper packOrderMapper;
    private final PackOrderBoxMapper packOrderBoxMapper;
    private final HuoMcLogisticsProvider huoMcProvider;
    private final PackOrderItemMapper packOrderItemMapper;
    private final ShipmentMapper shipmentMapper;
    private final LogisticsChannelMapper channelMapper;
    private final ChannelPriceRuleMapper channelPriceRuleMapper;
    private final AgentPriceRuleMapper agentPriceRuleMapper;
    private final ChinaPostApiService chinaPostApiService;
    private final LogisticsProviderFactory logisticsProviderFactory;

    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * 扫码入库
     * TODO: 大促高并发场景下，此接口需引入 RabbitMQ 消息队列进行异步削峰处理，
     *       当前采用数据库唯一索引（tracking_no UNIQUE）作为幂等防重保障。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ScanResultVO scanInStock(ScanInStockRequest request, Long operatorId) {
        Parcel parcel = parcelMapper.findByTrackingNo(request.getTrackingNo());
        if (parcel == null) {
            throw new BusinessException(ErrorCode.PARCEL_NOT_FOUND);
        }
        if (parcel.getStatus() != Parcel.Status.PENDING_IN) {
            throw new BusinessException(ErrorCode.PARCEL_STATUS_ERROR);
        }

        if (!Boolean.TRUE.equals(request.getIsAbnormal())) {
            throw new BusinessException("请从扫码入库页面完成称重和拍照后入库");
        }
        LambdaUpdateWrapper<Parcel> update = new LambdaUpdateWrapper<Parcel>()
                .eq(Parcel::getId, parcel.getId())
                .set(Parcel::getIsAbnormal, 1)
                .set(Parcel::getAbnormalType, request.getAbnormalType())
                .set(Parcel::getAbnormalRemark, request.getAbnormalRemark());
        parcelMapper.update(null, update);

        // 查询归属用户和货代信息
        SysUser user = sysUserMapper.selectById(parcel.getUserId());
        Agent agent = agentMapper.selectById(parcel.getAgentId());

        return ScanResultVO.builder()
                .parcelId(parcel.getId())
                .trackingNo(parcel.getTrackingNo())
                .systemNo(parcel.getSystemNo())
                .username(user != null ? user.getUsername() : "")
                .realName(user != null ? user.getRealName() : "")
                .agentName(agent != null ? agent.getCompanyName() : "")
                .goodsName(parcel.getGoodsName())
                .declaredValue(parcel.getDeclaredValue())
                .customerCode(parcel.getCustomerCode())
                .shelfNo(parcel.getShelfNo())
                .inTime(parcel.getInTime())
                .isAbnormal(true)
                .message("包裹已标记为异常件")
                .build();
    }

    /**
     * 称重录入并触发计费快照
     * 快照写入后锁定费用，不允许再次修改（订单状态机保障）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public WeighResultVO weighAndSnapshot(WeighPackRequest request, Long operatorId) {
        PackOrder order = packOrderMapper.selectById(request.getOrderId());
        if (order == null) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        // 只有已支付订单才能进行称重打包
        if (order.getPayStatus() != PackOrder.PayStatus.PAID) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_ERROR);
        }
        if (order.getStatus() != PackOrder.Status.PAID) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_ERROR);
        }

        LogisticsChannel channel = channelMapper.selectById(order.getChannelId());
        if (channel == null) {
            throw new BusinessException(ErrorCode.CHANNEL_NOT_FOUND);
        }

        // 计算材积重量
        BigDecimal volumeWeight = request.getLengthCm()
                .multiply(request.getWidthCm())
                .multiply(request.getHeightCm())
                .divide(BigDecimal.valueOf(channel.getVolumeDivisor()), 3, RoundingMode.HALF_UP);

        // 取实重与材积重中的较大值作为计费重量
        BigDecimal billingWeight = request.getActualWeight().max(volumeWeight);

        // 查询匹配的阶梯底价
        ChannelPriceRule priceRule = channelPriceRuleMapper.findMatchingRule(order.getChannelId(), billingWeight);
        if (priceRule == null) {
            throw new BusinessException(ErrorCode.CHANNEL_PRICE_NOT_CONFIGURED);
        }

        // 计算底价运费
        BigDecimal baseFreight = calculateBaseFreight(billingWeight, priceRule);

        // 计算货代加价
        BigDecimal agentMarkup = calculateAgentMarkup(order.getAgentId(), order.getChannelId(), baseFreight);

        // 计算增值服务费
        BigDecimal valueAddedFee = BigDecimal.ZERO;
        if (order.getSvcPhoto() != null && order.getSvcPhoto() == 1) valueAddedFee = valueAddedFee.add(VALUE_ADDED_PHOTO_FEE);
        if (order.getSvcReinforce() != null && order.getSvcReinforce() == 1) valueAddedFee = valueAddedFee.add(VALUE_ADDED_REINFORCE_FEE);
        if (order.getSvcRemovePackage() != null && order.getSvcRemovePackage() == 1) valueAddedFee = valueAddedFee.add(VALUE_ADDED_REMOVE_PACKAGE_FEE);

        BigDecimal totalFreight = baseFreight.add(agentMarkup);
        BigDecimal totalAmount = totalFreight.add(valueAddedFee);

        // 写入计费快照（核心：快照写入后锁定，状态流转为打包中）
        LambdaUpdateWrapper<PackOrder> update = new LambdaUpdateWrapper<PackOrder>()
                .eq(PackOrder::getId, order.getId())
                .set(PackOrder::getActualWeight, request.getActualWeight())
                .set(PackOrder::getVolumeWeight, volumeWeight)
                .set(PackOrder::getBillingWeight, billingWeight)
                .set(PackOrder::getLengthCm, request.getLengthCm())
                .set(PackOrder::getWidthCm, request.getWidthCm())
                .set(PackOrder::getHeightCm, request.getHeightCm())
                .set(PackOrder::getBaseFreight, baseFreight)
                .set(PackOrder::getAgentMarkup, agentMarkup)
                .set(PackOrder::getTotalFreight, totalFreight)
                .set(PackOrder::getValueAddedFee, valueAddedFee)
                .set(PackOrder::getTotalAmount, totalAmount)
                .set(PackOrder::getStatus, PackOrder.Status.PACKING)
                .set(PackOrder::getPackOperator, operatorId);
        packOrderMapper.update(null, update);

        // 更新该订单下所有包裹状态为打包中
        List<Long> parcelIds = packOrderItemMapper.findParcelIdsByOrderId(order.getId());
        if (!parcelIds.isEmpty()) {
            parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                    .in(Parcel::getId, parcelIds)
                    .set(Parcel::getStatus, Parcel.Status.PACKING));
        }

        log.info("订单 {} 称重计费快照写入完成，计费重量={}kg，总金额={}元",
                order.getOrderNo(), billingWeight, totalAmount);

        return WeighResultVO.builder()
                .orderId(order.getId())
                .orderNo(order.getOrderNo())
                .actualWeight(request.getActualWeight())
                .volumeWeight(volumeWeight)
                .billingWeight(billingWeight)
                .baseFreight(baseFreight)
                .agentMarkup(agentMarkup)
                .valueAddedFee(valueAddedFee)
                .totalAmount(totalAmount)
                .build();
    }

    /**
     * 分配国际干线单号，完成发货出库
     * 使用选定渠道获取运单与面单，等待实物扫码出库
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignShipment(AssignShipmentRequest request, Long operatorId) {
        PackOrder order = packOrderMapper.selectOne(new LambdaQueryWrapper<PackOrder>()
                .eq(PackOrder::getId, request.getOrderId())
                .last("FOR UPDATE"));
        if (order == null) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (operatorId == null && !Boolean.TRUE.equals(order.getBookingPending())) return;
        boolean readyToShip = order.getStatus() == PackOrder.Status.PENDING_SHIP
                && Integer.valueOf(PackOrder.PayStatus.PAID).equals(order.getPayStatus());
        if (!readyToShip) throw new BusinessException(ErrorCode.ORDER_STATUS_ERROR);

        Shipment existing = shipmentMapper.lockLatestByOrderId(order.getId());
        LogisticsChannel channel = order.getChannelId() == null ? null : channelMapper.selectById(order.getChannelId());
        if (channel == null || !Integer.valueOf(1).equals(channel.getStatus())) {
            throw new BusinessException("订单的发货渠道不存在或已停用，请核对渠道");
        }
        List<PackOrderBox> boxes = shipmentBoxes(order.getId());
        if (boxes.isEmpty() || !Integer.valueOf(boxes.size()).equals(order.getBoxCount())) {
            throw new BusinessException("请核对订单的成品箱打包记录");
        }
        if (order.getHuomcShipmentDetails() != null && !LogisticsChannel.ProviderType.HUOMC.equals(channel.getProviderType())) {
            throw new BusinessException("客户确认的货满舱渠道配置已变更，请恢复渠道配置后重试");
        }
        if (LogisticsChannel.ProviderType.HUOMC.equals(channel.getProviderType())) {
            syncHuomcBooking(order, channel, boxes, existing, request, operatorId);
            if (Boolean.TRUE.equals(order.getBookingPending())) {
                packOrderMapper.update(null, new LambdaUpdateWrapper<PackOrder>()
                        .eq(PackOrder::getId, order.getId()).set(PackOrder::getBookingPending, false));
            }
            return;
        }
        if (request.isRefreshOnly()) throw new BusinessException("当前渠道不支持自动补查");
        if (existing != null) return;
        if (boxes.size() > 1) {
            if (!LogisticsChannel.ProviderType.MANUAL.equals(channel.getProviderType())) {
                throw new BusinessException("当前渠道暂不支持多箱取号");
            }
            prepareManualBoxes(order, channel, boxes, request, operatorId);
            return;
        }
        LocalDate estimatedArrival = null;
        if (request.getEstimatedArrival() != null && !request.getEstimatedArrival().isBlank()) {
            try {
                estimatedArrival = LocalDate.parse(request.getEstimatedArrival());
            } catch (java.time.format.DateTimeParseException e) {
                throw new BusinessException("预计到达日期格式不正确");
            }
        }
        String internationalNo = request.getInternationalNo();
        String labelUrl = request.getLabelUrl();
        String labelBase64 = null;
        String shipperHawbCode = null;

        // 自动对接：根据渠道 providerType 选择供应商，支持货满舱/中邮/未来自研等
        if ((internationalNo == null || internationalNo.isBlank())
                && channel != null && channel.getProviderType() != null
                && !LogisticsChannel.ProviderType.MANUAL.equals(channel.getProviderType())) {

            // 优先使用可插拔工厂（支持 HUOMC 等新供应商）
            LogisticsProvider provider = logisticsProviderFactory.getProvider(channel.getProviderType());
            if (provider != null) {
                try {
                    List<Long> parcelIds = packOrderItemMapper.findParcelIdsByOrderId(order.getId());
                    List<Parcel> parcels = parcelIds.stream()
                            .map(parcelMapper::selectById)
                            .filter(p -> p != null)
                            .collect(Collectors.toList());
                    List<ParcelItem> items = parcelIds.stream()
                            .flatMap(pid -> parcelItemMapper.findByParcelId(pid).stream())
                            .collect(Collectors.toList());

                    ShipmentResult result = provider.submitShipment(order, channel, parcels, items);
                    internationalNo = result.getChannelWaybillNo() != null && !result.getChannelWaybillNo().isBlank()
                            ? result.getChannelWaybillNo() : result.getProviderWaybillNo();
                    labelUrl = result.getLabelUrl() != null ? result.getLabelUrl() : labelUrl;
                    labelBase64 = result.getLabelBase64();
                    // 保存货满舱客户参考号，供后续轨迹查询使用
                    if (result.getOurOrderNo() != null) {
                        shipperHawbCode = result.getOurOrderNo();
                    }
                    log.info("[{}] 自动下单成功，运单号：{}，面单URL：{}",
                            channel.getProviderType(), internationalNo, labelUrl);
                } catch (Exception e) {
                    if (LogisticsChannel.ProviderType.HUOMC.equals(channel.getProviderType())) {
                        if (e instanceof BusinessException businessError) throw businessError;
                        throw new BusinessException("货满舱建单未确认。再次操作前请按集运订单号核对货满舱记录");
                    }
                    log.error("[{}] 自动下单失败，降级为手工录入: {}", channel.getProviderType(), e.getMessage());
                    if (internationalNo == null) {
                        internationalNo = request.getInternationalNo();
                    }
                }
            } else if (LogisticsChannel.ProviderType.CHINA_POST.equals(channel.getProviderType())
                    && channel.getPostEcCompanyId() != null) {
                // 兼容旧版中邮直连逻辑
                try {
                    internationalNo = submitToChinesePost(order, channel, request, operatorId);
                    labelBase64 = chinaPostApiService.getLabelPdf(
                            internationalNo,
                            channel.getPostEcCompanyId(),
                            channel.getPostApiSecret());
                    log.info("中邮接口获取运单号成功：{}，面单已获取", internationalNo);
                } catch (Exception e) {
                    log.error("调用中国邮政接口失败，降级为手工录入: {}", e.getMessage());
                    if (internationalNo == null) {
                        internationalNo = request.getInternationalNo();
                    }
                }
            }
        }

        if (internationalNo == null || internationalNo.isBlank()) {
            if (channel != null && LogisticsChannel.ProviderType.HUOMC.equals(channel.getProviderType())) {
                throw new BusinessException("货满舱可能已建单但尚未返回运单号。请先用集运订单号查询货满舱记录，勿重复下单");
            }
            throw new BusinessException("未取得国际运单号，请查询服务商运单或录入已获取的运单号");
        }

        // 创建发货记录
        Shipment shipment = new Shipment();
        shipment.setOrderId(order.getId());
        shipment.setInternationalNo(internationalNo);
        shipment.setCarrier(request.getCarrier() != null ? request.getCarrier()
                : (channel != null ? channel.getName() : null));
        shipment.setTrackingUrl(request.getTrackingUrl());
        shipment.setLabelUrl(labelUrl);
        shipment.setLabelBase64(labelBase64);
        shipment.setShipperHawbCode(shipperHawbCode);
        shipment.setCustomsDocUrl(request.getCustomsDocUrl());
        shipment.setStatus(Shipment.PREPARED);
        shipment.setOperatorId(operatorId);
        shipment.setEstimatedArrival(estimatedArrival);
        shipmentMapper.insert(shipment);
        recordWaybill(order, operatorId);
    }

    private List<PackOrderBox> shipmentBoxes(Long orderId) {
        return packOrderBoxMapper.selectList(new LambdaQueryWrapper<PackOrderBox>()
                .eq(PackOrderBox::getOrderId, orderId).orderByAsc(PackOrderBox::getId));
    }

    private void syncHuomcBooking(PackOrder order, LogisticsChannel channel, List<PackOrderBox> boxes,
                                  Shipment existing, AssignShipmentRequest request, Long operatorId) {
        if (StringUtils.hasText(request.getInternationalNo()) || request.getBoxTrackingNos() != null) {
            throw new BusinessException("货满舱运单请用集运订单号补查，避免混用外部单号");
        }
        ShipmentResult result;
        try {
            result = existing != null || request.isRefreshOnly()
                    ? huoMcProvider.refreshShipment(order.getOrderNo(), true)
                    : huoMcProvider.submitShipment(order, channel, List.of(), List.of());
        } catch (BusinessException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new BusinessException("货满舱操作未确认，请按集运订单号补查并核对服务商记录");
        }

        boolean hadNumber = existing != null && hasWaybill(existing);
        Shipment shipment = existing != null ? existing : newPreparedShipment(order, channel, operatorId);
        shipment.setShipperHawbCode(order.getOrderNo());
        if (StringUtils.hasText(result.getProviderWaybillNo())) shipment.setProviderWaybillNo(result.getProviderWaybillNo());
        if (StringUtils.hasText(result.getChannelWaybillNo())) shipment.setChannelWaybillNo(result.getChannelWaybillNo());
        if (StringUtils.hasText(result.getHuomcWaybillNo())) shipment.setHuomcWaybillNo(result.getHuomcWaybillNo());
        if (isLabelUrl(result.getLabelUrl())) shipment.setLabelUrl(result.getLabelUrl());
        for (PackOrderBox box : boxes) {
            var remote = result.getBoxes().stream().filter(value -> box.getBoxNo().equals(value.boxNo())).findFirst();
            String trackNo = remote.map(ShipmentResult.BoxShipping::trackNo).orElse(null);
            if (StringUtils.hasText(trackNo)) box.setCarrierTrackNo(trackNo);
            if (!StringUtils.hasText(box.getCarrierTrackNo()) && boxes.size() == 1
                    && StringUtils.hasText(shipment.getChannelWaybillNo())) {
                box.setCarrierTrackNo(shipment.getChannelWaybillNo());
            }
            remote.map(ShipmentResult.BoxShipping::labelUrl).filter(WmsServiceImpl::isLabelUrl).ifPresent(box::setCarrierLabelUrl);
            packOrderBoxMapper.updateById(box);
        }
        if (boxes.size() == 1) shipment.setInternationalNo(boxes.getFirst().getCarrierTrackNo());
        else shipment.setInternationalNo(shipment.getChannelWaybillNo());
        if (existing == null) shipmentMapper.insert(shipment);
        else shipmentMapper.updateById(shipment);
        if (!hadNumber && hasWaybill(shipment)) recordWaybill(order, operatorId);
    }

    private boolean hasWaybill(Shipment shipment) {
        return StringUtils.hasText(shipment.getInternationalNo()) || StringUtils.hasText(shipment.getChannelWaybillNo())
                || StringUtils.hasText(shipment.getProviderWaybillNo()) || StringUtils.hasText(shipment.getHuomcWaybillNo());
    }

    private void recordWaybill(PackOrder order, Long operatorId) {
        historyJdbc.update("""
                INSERT INTO order_logs (order_id, order_no, operation_type, description, operator_id, operator_role, created_at)
                VALUES (?, ?, 'WAYBILL_READY', '运单生成', ?, 'STAFF', CURRENT_TIMESTAMP)
                """, order.getId(), order.getOrderNo(), operatorId);
    }

    private Shipment newPreparedShipment(PackOrder order, LogisticsChannel channel, Long operatorId) {
        Shipment shipment = new Shipment();
        shipment.setOrderId(order.getId());
        shipment.setCarrier(channel.getName());
        shipment.setOperatorId(operatorId);
        shipment.setStatus(Shipment.PREPARED);
        return shipment;
    }

    private void prepareManualBoxes(PackOrder order, LogisticsChannel channel, List<PackOrderBox> boxes,
                                    AssignShipmentRequest request, Long operatorId) {
        Map<String, String> trackingNos = request.getBoxTrackingNos();
        if (trackingNos == null || trackingNos.size() != boxes.size()
                || boxes.stream().anyMatch(box -> !StringUtils.hasText(trackingNos.get(box.getBoxNo())))) {
            throw new BusinessException("请逐箱录入承运商运单号");
        }
        if (trackingNos.values().stream().map(String::strip).distinct().count() != boxes.size()) {
            throw new BusinessException("每箱须使用独立的承运商运单号");
        }
        for (PackOrderBox box : boxes) {
            box.setCarrierTrackNo(trackingNos.get(box.getBoxNo()).strip());
            packOrderBoxMapper.updateById(box);
        }
        Shipment shipment = newPreparedShipment(order, channel, operatorId);
        if (StringUtils.hasText(request.getCarrier())) shipment.setCarrier(request.getCarrier());
        if (StringUtils.hasText(request.getEstimatedArrival())) {
            try {
                shipment.setEstimatedArrival(LocalDate.parse(request.getEstimatedArrival()));
            } catch (java.time.format.DateTimeParseException e) {
                throw new BusinessException("预计到达日期格式不正确");
            }
        }
        shipmentMapper.insert(shipment);
        recordWaybill(order, operatorId);
    }

    public static boolean isLabelUrl(String value) {
        if (!StringUtils.hasText(value)) return false;
        try {
            java.net.URI uri = java.net.URI.create(value);
            return uri.getHost() != null && ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ShipScanResult scanShipment(String trackingNo, Long operatorId) {
        String code = trackingNo.strip();
        Parcel parcel = parcelMapper.findByTrackingNo(code);
        List<Long> orders = parcel == null ? List.of() : packOrderItemMapper.findShippingOrderIds(parcel.getId());
        List<PackOrderBox> matchingBoxes = packOrderBoxMapper.selectList(new LambdaQueryWrapper<PackOrderBox>()
                .eq(PackOrderBox::getBoxNo, code));
        if (!matchingBoxes.isEmpty() && !orders.isEmpty()) throw new BusinessException("单号同时匹配成品箱和小包裹，请核对");
        if (orders.isEmpty()) orders = matchingBoxes.stream().map(PackOrderBox::getOrderId).distinct().toList();
        if (orders.size() != 1) throw new BusinessException("该单号没有唯一对应的待发货或已发货订单");

        PackOrder order = packOrderMapper.selectOne(new LambdaQueryWrapper<PackOrder>()
                .eq(PackOrder::getId, orders.getFirst()).last("FOR UPDATE"));
        if (order == null) throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        Shipment shipment = shipmentMapper.lockLatestByOrderId(order.getId());
        if (shipment == null) throw new BusinessException("请先获取承运商运单号，再扫码出库");
        List<PackOrderBox> boxes = shipmentBoxes(order.getId());
        List<PackOrderItem> items = packOrderItemMapper.selectList(new LambdaQueryWrapper<PackOrderItem>()
                .eq(PackOrderItem::getOrderId, order.getId()));
        PackOrderBox box = resolveScannedBox(code, parcel, items, boxes, matchingBoxes.isEmpty());
        String internationalNo = box.getCarrierTrackNo();
        if (!StringUtils.hasText(internationalNo) && boxes.size() == 1) internationalNo = shipment.getInternationalNo();
        boolean orderShipped = order.getStatus() == PackOrder.Status.SHIPPED || order.getStatus() == PackOrder.Status.COMPLETED;
        if (orderShipped || box.getDispatchedAt() != null) {
            return new ShipScanResult(order.getOrderNo(), internationalNo, true, box.getBoxNo(), orderShipped);
        }
        if (order.getStatus() != PackOrder.Status.PENDING_SHIP || !Integer.valueOf(PackOrder.PayStatus.PAID).equals(order.getPayStatus())
                || !Integer.valueOf(Shipment.PREPARED).equals(shipment.getStatus())) {
            throw new BusinessException("订单尚未确认收款或当前状态不能发货");
        }
        if (!StringUtils.hasText(internationalNo)) throw new BusinessException("该箱尚未取得承运商运单号");
        LogisticsChannel channel = order.getChannelId() == null ? null : channelMapper.selectById(order.getChannelId());
        boolean huomc = order.getCustomerShippingDeclaration() != null
                || channel != null && LogisticsChannel.ProviderType.HUOMC.equals(channel.getProviderType());
        if (huomc && !isLabelUrl(shipment.getLabelUrl()) && !isLabelUrl(box.getCarrierLabelUrl())) {
            throw new BusinessException("该箱尚未取得正式面单，请补查并贴好面单后再出库");
        }

        List<Long> parcelIds = items.stream()
                .filter(item -> box.getId().equals(item.getPackedBoxId()) || boxes.size() == 1 && item.getPackedBoxId() == null)
                .map(PackOrderItem::getParcelId).toList();
        if (parcelIds.isEmpty()) throw new BusinessException("该箱没有关联的小包裹");
        LocalDateTime now = LocalDateTime.now();
        box.setDispatchedAt(now);
        packOrderBoxMapper.updateById(box);
        parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                .in(Parcel::getId, parcelIds)
                .set(Parcel::getStatus, Parcel.Status.SHIPPED)
                .set(Parcel::getShipWeight, boxes.size() == 1 ? order.getActualWeight() : box.getSealedWeight())
                .set(Parcel::getChargeableWeight, boxes.size() == 1 ? order.getBillingWeight() : box.getBillingWeight())
                .set(Parcel::getProviderWaybillNo, huomc ? shipment.getProviderWaybillNo() : internationalNo)
                .set(Parcel::getChannelWaybillNo, huomc ? shipment.getChannelWaybillNo() : internationalNo)
                .set(Parcel::getTransportMode, channel != null ? channel.getTransferType() : null)
                .set(Parcel::getServiceChannel, channel != null ? channel.getName() : null)
                .set(boxes.size() == 1, Parcel::getReceivableAmount, order.getTotalAmount())
                .set(boxes.size() == 1, Parcel::getPayableAmount, order.getBaseFreight())
                .set(boxes.size() == 1, Parcel::getProfitAmount,
                        order.getTotalAmount() != null && order.getBaseFreight() != null
                                ? order.getTotalAmount().subtract(order.getBaseFreight()) : null));

        String message = "扫码出库 · " + box.getBoxNo() + " · " + internationalNo;
        historyJdbc.update("""
                INSERT INTO package_logs (parcel_id, tracking_no, operation_type, description, operator_id, operator_role, created_at)
                SELECT p.id, p.tracking_no, 'BOX_DISPATCH', ?, ?, 'STAFF', ?
                FROM parcel p JOIN pack_order_item i ON i.parcel_id=p.id
                WHERE i.order_id=? AND (i.packed_box_id=? OR (?=1 AND i.packed_box_id IS NULL))
                """, message, operatorId, now, order.getId(), box.getId(), boxes.size());
        historyJdbc.update("""
                INSERT INTO order_logs (order_id, order_no, operation_type, description, operator_id, operator_role, created_at)
                VALUES (?, ?, 'BOX_DISPATCH', ?, ?, 'STAFF', ?)
                """, order.getId(), order.getOrderNo(), message, operatorId, now);
        orderShipped = boxes.stream().allMatch(item -> item.getDispatchedAt() != null);
        if (orderShipped) {
            shipment.setStatus(Shipment.DISPATCHED);
            shipment.setShipTime(now);
            shipment.setOperatorId(operatorId);
            shipmentMapper.updateById(shipment);
            packOrderMapper.update(null, new LambdaUpdateWrapper<PackOrder>()
                    .eq(PackOrder::getId, order.getId())
                    .set(PackOrder::getStatus, PackOrder.Status.SHIPPED)
                    .set(PackOrder::getShipTime, now));
        }
        return new ShipScanResult(order.getOrderNo(), internationalNo, false, box.getBoxNo(), orderShipped);
    }

    private PackOrderBox resolveScannedBox(String code, Parcel parcel, List<PackOrderItem> items,
                                          List<PackOrderBox> boxes, boolean byParcel) {
        if (!byParcel) {
            return boxes.stream().filter(box -> code.equalsIgnoreCase(box.getBoxNo())).findFirst()
                    .orElseThrow(() -> new BusinessException("未找到该成品箱"));
        }
        var item = items.stream().filter(value -> Objects.equals(value.getParcelId(), parcel.getId())).findFirst()
                .orElseThrow(() -> new BusinessException("小包裹未关联成品箱"));
        if (item.getPackedBoxId() == null && boxes.size() == 1) return boxes.getFirst();
        return boxes.stream().filter(box -> box.getId().equals(item.getPackedBoxId())).findFirst()
                .orElseThrow(() -> new BusinessException("小包裹未关联成品箱，请核对分箱记录"));
    }

    /**
     * 组装并提交中国邮政下单请求，返回邮政运单号
     */
    private String submitToChinesePost(PackOrder order, LogisticsChannel channel,
                                        AssignShipmentRequest request, Long operatorId) {
        List<Long> parcelIds = packOrderItemMapper.findParcelIdsByOrderId(order.getId());
        if (parcelIds.isEmpty()) {
            throw new BusinessException("订单中无包裹，无法提交邮政");
        }

        // 取第一个包裹的收件人信息作为代表（集运模式下同一订单收件人相同）
        Parcel firstParcel = parcelMapper.selectById(parcelIds.get(0));
        if (firstParcel == null) {
            throw new BusinessException("包裹信息不存在");
        }

        // 汇总所有包裹的商品明细
        List<ChinaPostOrderRequest.CargoItem> cargoItems = parcelIds.stream()
                .flatMap(pid -> parcelItemMapper.findByParcelId(pid).stream())
                .map(item -> ChinaPostOrderRequest.CargoItem.builder()
                        .cargoNo(String.valueOf(item.getId()))
                        .cargoName(item.getCargoName())
                        .cargoNameEn(item.getCargoNameEn())
                        .cargoTypeName(item.getCargoTypeName())
                        .cargoTypeNameEn(item.getCargoTypeNameEn())
                        .cargoOriginName(item.getCargoOriginName() != null ? item.getCargoOriginName() : "CN")
                        .cargoQuantity(item.getCargoQuantity())
                        .cargoValue(item.getCargoValue() != null ? item.getCargoValue().doubleValue() : 0.0)
                        .cost(item.getCost() != null ? item.getCost().doubleValue() : 0.0)
                        .cargoCurrency(item.getCargoCurrency() != null ? item.getCargoCurrency() : "USD")
                        .carogoWeight(item.getCarogoWeight())
                        .cargoDescription(item.getCargoDescription())
                        .cargoSerial(item.getCargoSerial())
                        .unit(item.getUnit() != null ? item.getUnit() : "个")
                        .build())
                .collect(Collectors.toList());

        // 寄件人（仓库地址，固定配置）
        ChinaPostOrderRequest.AddressNode sender = ChinaPostOrderRequest.AddressNode.builder()
                .name("集运仓库")
                .nation("CN")
                .province("广东")
                .city("广州")
                .address("集运平台仓库地址")
                .mobile("13800000000")
                .linker("仓库管理员")
                .postCode("510000")
                .build();

        // 收件人（从包裹快照取）
        ChinaPostOrderRequest.AddressNode receiver = ChinaPostOrderRequest.AddressNode.builder()
                .name(firstParcel.getReceiverName())
                .company(firstParcel.getReceiverCompany())
                .linker(firstParcel.getReceiverLinker() != null
                        ? firstParcel.getReceiverLinker() : firstParcel.getReceiverName())
                .mobile(firstParcel.getReceiverMobile())
                .phone(firstParcel.getReceiverPhone())
                .email(firstParcel.getReceiverEmail())
                .nation(firstParcel.getReceiverNation())
                .province(firstParcel.getReceiverProvince())
                .city(firstParcel.getReceiverCity())
                .county(firstParcel.getReceiverCounty())
                .address(firstParcel.getReceiverAddress())
                .postCode(firstParcel.getReceiverPostCode())
                .build();

        // 计算内件总重量和总价值
        int totalWeightG = cargoItems.stream()
                .mapToInt(c -> c.getCarogoWeight() != null ? c.getCarogoWeight() : 0)
                .sum();
        double totalValue = cargoItems.stream()
                .mapToDouble(c -> (c.getCost() != null ? c.getCost() : 0)
                        * (c.getCargoQuantity() != null ? c.getCargoQuantity() : 1))
                .sum();

        int weightG = order.getActualWeight() != null
                ? order.getActualWeight().multiply(BigDecimal.valueOf(1000)).intValue() : 0;

        ChinaPostOrderRequest postRequest = ChinaPostOrderRequest.builder()
                .createdTime(LocalDateTime.now().format(DATETIME_FMT))
                .senderNo(channel.getPostEcCompanyId())
                .mailType(channel.getPostMailType() != null ? channel.getPostMailType() : "")
                .whCode(channel.getPostWhCode())
                .logisticsOrderNo(order.getOrderNo())
                .bizProductNo(channel.getPostBizProductNo())
                .weight(weightG)
                .length(order.getLengthCm() != null ? order.getLengthCm().doubleValue() : null)
                .width(order.getWidthCm() != null ? order.getWidthCm().doubleValue() : null)
                .height(order.getHeightCm() != null ? order.getHeightCm().doubleValue() : null)
                .contentsTotalWeight(totalWeightG > 0 ? totalWeightG : weightG)
                .contentsTotalValue(totalValue)
                .declareCurrCode(firstParcel.getDeclareCurrCode() != null ? firstParcel.getDeclareCurrCode() : "USD")
                .transferType(channel.getTransferType())
                .batteryFlag(firstParcel.getBatteryFlag() != null ? String.valueOf(firstParcel.getBatteryFlag()) : "0")
                .mailFlag(firstParcel.getMailFlag())
                .taxId(firstParcel.getReceiverTaxId())
                .prepaymentOfVat(firstParcel.getPrepaymentOfVat())
                .valuableFlag(firstParcel.getValuableFlag())
                .undeliveryOption(firstParcel.getUndeliveryOption())
                .declareSource(firstParcel.getDeclareSource() != null ? firstParcel.getDeclareSource() : "2")
                .declareType(firstParcel.getDeclareType() != null ? firstParcel.getDeclareType() : "1")
                .forecastshut("0")
                .mailSign("2")
                .barcode(order.getOrderNo())
                .sender(sender)
                .receiver(receiver)
                .items(cargoItems)
                .build();

        return chinaPostApiService.submitOrderAndGetWaybill(
                postRequest, channel.getPostEcCompanyId(), channel.getPostApiSecret());
    }

    @Override
    public IPage<ParcelVO> pageParcelList(Integer current, Integer size, Integer status, String keyword) {
        Page<ParcelVO> page = new Page<>(current, size);
        LambdaQueryWrapper<Parcel> wrapper = new LambdaQueryWrapper<Parcel>()
                .eq(status != null, Parcel::getStatus, status)
                .like(keyword != null && !keyword.isBlank(), Parcel::getTrackingNo, keyword)
                .eq(Parcel::getDeleted, 0)
                .orderByDesc(Parcel::getCreatedAt);

        // 使用简单分页查询，再手动组装 VO
        Page<Parcel> parcelPage = new Page<>(current, size);
        parcelMapper.selectPage(parcelPage, wrapper);

        Page<ParcelVO> voPage = new Page<>(parcelPage.getCurrent(), parcelPage.getSize(), parcelPage.getTotal());
        voPage.setRecords(parcelPage.getRecords().stream().map(p -> {
            ParcelVO vo = new ParcelVO();
            vo.setId(p.getId());
            vo.setUserId(p.getUserId());
            vo.setAgentId(p.getAgentId());
            vo.setTrackingNo(p.getTrackingNo());
            vo.setCarrier(p.getCarrier());
            vo.setGoodsName(p.getGoodsName());
            vo.setDeclaredValue(p.getDeclaredValue());
            vo.setQuantity(p.getQuantity());
            vo.setShelfNo(p.getShelfNo());
            vo.setStatus(p.getStatus());
            vo.setInTime(p.getInTime());
            vo.setIsAbnormal(p.getIsAbnormal());
            vo.setAbnormalType(p.getAbnormalType());
            vo.setAbnormalRemark(p.getAbnormalRemark());
            vo.setPhotoUrls(p.getPhotoUrls());
            vo.setRemark(p.getRemark());
            vo.setCreatedAt(p.getCreatedAt());
            return vo;
        }).toList());
        return voPage;
    }

    @Override
    public String exportLabel(Long orderId) {
        PackOrder order = packOrderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (!order.canPrintShipmentLabel()) throw new BusinessException("确认到账后才能打印面单");
        Shipment shipment = shipmentMapper.selectOne(
                new LambdaQueryWrapper<Shipment>().eq(Shipment::getOrderId, orderId)
        );
        if (shipment == null || shipment.getLabelUrl() == null) {
            throw new BusinessException("面单尚未生成，请先分配国际运单号");
        }
        return shipment.getLabelUrl();
    }

    /**
     * 根据阶梯底价规则计算运费
     */
    private BigDecimal calculateBaseFreight(BigDecimal billingWeight, ChannelPriceRule rule) {
        // 如果计费重量 <= 首重
        if (billingWeight.compareTo(rule.getFirstWeight()) <= 0) {
            return rule.getFirstPrice();
        }
        // 超出首重部分，按续重单价计算
        BigDecimal exceedWeight = billingWeight.subtract(rule.getFirstWeight());
        // 向上取整续重段数
        BigDecimal additionalUnits = exceedWeight
                .divide(rule.getAdditionalWeight(), 0, RoundingMode.CEILING);
        BigDecimal additionalCost = additionalUnits.multiply(rule.getAdditionalPrice());
        return rule.getFirstPrice().add(additionalCost);
    }

    /**
     * 计算货代加价金额
     * 底价保护：加价后结算金额不得低于平台底价（加价值最低为0）
     */
    private BigDecimal calculateAgentMarkup(Long agentId, Long channelId, BigDecimal baseFreight) {
        AgentPriceRule agentRule = agentPriceRuleMapper.findByAgentAndChannel(agentId, channelId);
        if (agentRule == null || agentRule.getMarkupValue() == null) {
            return BigDecimal.ZERO;
        }

        BigDecimal markup;
        if ("PERCENT".equals(agentRule.getMarkupType())) {
            markup = baseFreight.multiply(agentRule.getMarkupValue()).setScale(2, RoundingMode.HALF_UP);
        } else {
            markup = agentRule.getMarkupValue().setScale(2, RoundingMode.HALF_UP);
        }

        // 底价保护：加价不得为负数
        if (markup.compareTo(BigDecimal.ZERO) < 0) {
            log.warn("货代 {} 渠道 {} 加价计算结果为负数，已重置为0（底价保护）", agentId, channelId);
            return BigDecimal.ZERO;
        }
        return markup;
    }
}
