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

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class WmsServiceImpl implements WmsService {

    private static final BigDecimal VALUE_ADDED_PHOTO_FEE = new BigDecimal("2.00");
    private static final BigDecimal VALUE_ADDED_REINFORCE_FEE = new BigDecimal("3.00");
    private static final BigDecimal VALUE_ADDED_REMOVE_PACKAGE_FEE = new BigDecimal("1.00");

    private final ParcelMapper parcelMapper;
    private final ParcelItemMapper parcelItemMapper;
    private final SysUserMapper sysUserMapper;
    private final AgentMapper agentMapper;
    private final PackOrderMapper packOrderMapper;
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

        boolean isAbnormal = Boolean.TRUE.equals(request.getIsAbnormal());

        // 更新包裹状态为已入库，记录货架位
        LambdaUpdateWrapper<Parcel> update = new LambdaUpdateWrapper<Parcel>()
                .eq(Parcel::getId, parcel.getId())
                .set(Parcel::getStatus, isAbnormal ? Parcel.Status.PENDING_IN : Parcel.Status.IN_STOCK)
                .set(Parcel::getShelfNo, request.getShelfNo())
                .set(request.getWarehouseCode() != null, Parcel::getWarehouseCode, request.getWarehouseCode())
                .set(Parcel::getInTime, LocalDateTime.now())
                .set(Parcel::getInOperator, operatorId)
                .set(request.getReceiveWeight() != null, Parcel::getReceiveWeight, request.getReceiveWeight())
                .set(request.getInternalRemark() != null, Parcel::getInternalRemark, request.getInternalRemark())
                .set(Parcel::getIsAbnormal, isAbnormal ? 1 : 0)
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
                .shelfNo(request.getShelfNo())
                .inTime(LocalDateTime.now())
                .isAbnormal(isAbnormal)
                .message(isAbnormal ? "包裹已标记为异常件" : "包裹入库成功")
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
     * 若渠道配置了中国邮政对接，则自动调用邮政接口获取运单号和面单PDF
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignShipment(AssignShipmentRequest request, Long operatorId) {
        PackOrder order = packOrderMapper.selectById(request.getOrderId());
        if (order == null) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (order.getStatus() != PackOrder.Status.PACKING) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_ERROR);
        }

        LogisticsChannel channel = channelMapper.selectById(order.getChannelId());
        String internationalNo = request.getInternationalNo();
        String labelUrl = request.getLabelUrl();
        String labelBase64 = null;
        String shipperHawbCode = null;

        // 自动对接：根据渠道 providerType 选择供应商，支持货满舱/中邮/未来自研等
        if (channel != null && channel.getProviderType() != null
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
                    internationalNo = result.getChannelWaybillNo() != null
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

        // 创建发货记录
        Shipment shipment = new Shipment();
        shipment.setOrderId(order.getId());
        shipment.setInternationalNo(internationalNo);
        shipment.setCarrier(request.getCarrier() != null ? request.getCarrier()
                : (channel != null ? channel.getName() : null));
        shipment.setShipTime(LocalDateTime.now());
        shipment.setTrackingUrl(request.getTrackingUrl());
        shipment.setLabelUrl(labelUrl);
        shipment.setLabelBase64(labelBase64);
        shipment.setShipperHawbCode(shipperHawbCode);
        shipment.setCustomsDocUrl(request.getCustomsDocUrl());
        shipment.setStatus(1);
        shipment.setOperatorId(operatorId);
        if (request.getEstimatedArrival() != null && !request.getEstimatedArrival().isBlank()) {
            shipment.setEstimatedArrival(LocalDate.parse(request.getEstimatedArrival()));
        }
        shipmentMapper.insert(shipment);

        // 更新订单状态为已发货
        packOrderMapper.update(null, new LambdaUpdateWrapper<PackOrder>()
                .eq(PackOrder::getId, order.getId())
                .set(PackOrder::getStatus, PackOrder.Status.SHIPPED)
                .set(PackOrder::getPackTime, LocalDateTime.now()));

        // 更新包裹状态为已发货
        List<Long> parcelIds = packOrderItemMapper.findParcelIdsByOrderId(order.getId());
        if (!parcelIds.isEmpty()) {
            parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                    .in(Parcel::getId, parcelIds)
                    .set(Parcel::getStatus, Parcel.Status.SHIPPED)
                    .set(Parcel::getShipWeight, order.getActualWeight())
                    .set(Parcel::getChargeableWeight, order.getBillingWeight())
                    .set(Parcel::getProviderWaybillNo, internationalNo)
                    .set(Parcel::getChannelWaybillNo, internationalNo)
                    .set(Parcel::getTransportMode, channel != null ? channel.getTransferType() : null)
                    .set(Parcel::getServiceChannel, channel != null ? channel.getName() : null)
                    .set(Parcel::getReceivableAmount, order.getTotalAmount())
                    .set(Parcel::getPayableAmount, order.getBaseFreight())
                    .set(Parcel::getProfitAmount, order.getTotalAmount() != null && order.getBaseFreight() != null
                            ? order.getTotalAmount().subtract(order.getBaseFreight()) : null)
                    .set(Parcel::getSignTime, LocalDateTime.now()));
        }

        log.info("订单 {} 发货完成，国际运单号：{}", order.getOrderNo(), internationalNo);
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
