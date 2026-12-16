package com.warehouse.integration.provider;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.warehouse.common.BusinessException;
import com.warehouse.integration.huomc.HuoMcApiService;
import com.warehouse.integration.huomc.HuoMcBookingGuard;
import com.warehouse.integration.huomc.HuoMcOrderRequest;
import com.warehouse.integration.huomc.HuoMcOrderResponse;
import com.warehouse.integration.huomc.HuoMcShipmentDetails;
import com.warehouse.module.channel.entity.LogisticsChannel;
import com.warehouse.module.order.entity.PackOrder;
import com.warehouse.module.order.entity.PackOrderBox;
import com.warehouse.module.order.mapper.PackOrderBoxMapper;
import com.warehouse.module.parcel.entity.Parcel;
import com.warehouse.module.parcel.entity.ParcelItem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.HashSet;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class HuoMcLogisticsProvider implements LogisticsProvider {

    private final com.warehouse.module.adminops.mapper.WarehouseMapper warehouses;
    private final HuoMcApiService huoMcApiService;
    private final PackOrderBoxMapper packOrderBoxMapper;
    private final ObjectMapper objectMapper;
    private final HuoMcBookingGuard bookingGuard;

    @Override
    public String getProviderType() {
        return LogisticsChannel.ProviderType.HUOMC;
    }

    @Override
    public ShipmentResult submitShipment(PackOrder order, LogisticsChannel channel, List<Parcel> parcels, List<ParcelItem> items) {
        HuoMcShipmentDetails details = HuoMcShipmentDetails.read(objectMapper, order.getHuomcShipmentDetails());
        if (details == null) {
            throw new BusinessException("订单缺少已确认的货满舱收件或申报资料");
        }
        List<PackOrderBox> boxes = packOrderBoxMapper.selectList(new LambdaQueryWrapper<PackOrderBox>()
                .eq(PackOrderBox::getOrderId, order.getId()));
        HuoMcOrderRequest payload = withSender(order, channel, boxes, details);
        String reference = order.getOrderNo();
        var result = huoMcApiService.queryTrackNo(reference);
        if (result == null) {
            if (!bookingGuard.claim(order.getId(), reference)) {
                throw new BusinessException("上一笔货满舱建单结果未确认。请核对服务商记录，再用补查取回运单");
            }
            result = huoMcApiService.createOrder(payload);
        }
        return resolveShipping(reference, result, true);
    }

    public ShipmentResult refreshShipment(String reference, boolean includeLabel) {
        var result = huoMcApiService.queryTrackNo(reference);
        if (result == null) throw new BusinessException("货满舱暂未查到该运单，请核对后再补查");
        return resolveShipping(reference, result, includeLabel);
    }

    private ShipmentResult resolveShipping(String reference, HuoMcOrderResponse.CreateOrderData result, boolean includeLabel) {
        String labelUrl = null;
        if (includeLabel) {
            try {
                labelUrl = huoMcApiService.getLabelUrl(reference);
            } catch (Exception e) {
                log.warn("货满舱面单暂不可用，客户单号 {}", reference);
            }
        }

        List<ShipmentResult.BoxShipping> boxes = result.getPackagesList() == null ? List.of()
                : result.getPackagesList().stream().filter(java.util.Objects::nonNull)
                .map(box -> new ShipmentResult.BoxShipping(box.getBoxNo(), box.getTrackNo(), box.getLabel())).toList();

        return ShipmentResult.builder()
                .ourOrderNo(reference)
                .providerWaybillNo(result.getServerHawbCode())
                .channelWaybillNo(result.getChannelHawbCode())
                .huomcWaybillNo(result.getHmcHawbCode())
                .labelUrl(labelUrl)
                .boxes(boxes)
                .providerType(LogisticsChannel.ProviderType.HUOMC)
                .build();
    }

    public void requireAvailableDestination(PackOrder order, LogisticsChannel channel, List<PackOrderBox> boxes, HuoMcShipmentDetails details) {
        if (!supportsCountry(channel, details.countryCode())) {
            throw new BusinessException("所选运输方式未配置该目的国家或地区");
        }
        var request = withSender(order, channel, boxes, details);
        request.setShipperHawbCode(null);
        List<HuoMcOrderResponse.TrialFeeData> quotes;
        try {
            quotes = huoMcApiService.trialFee(request);
        } catch (RuntimeException e) {
            throw new BusinessException("无法向货满舱验证该线路和目的地，请检查渠道与申报资料后重试");
        }
        if (quotes == null || quotes.stream().noneMatch(quote -> quote != null && channel.getHuomcProductCode().equals(quote.getProductCode()))) {
            throw new BusinessException("货满舱未返回所选运输方式的试算结果，请核对目的地或更换渠道");
        }
    }

    public static boolean supportsCountry(LogisticsChannel channel, String countryCode) {
        if (!StringUtils.hasText(channel.getSupportedNations())) return true;
        var countries = java.util.Arrays.stream(channel.getSupportedNations().split("[^A-Za-z]+"))
                .filter(value -> value.length() == 2)
                .map(value -> value.toUpperCase(java.util.Locale.ROOT))
                .collect(Collectors.toSet());
        return countries.isEmpty() || countries.contains(countryCode);
    }

    private HuoMcOrderRequest withSender(PackOrder order, LogisticsChannel channel, List<PackOrderBox> boxes, HuoMcShipmentDetails details) {
        var request = buildRequest(order,channel,boxes,details);
        if (request.getShipperInfo()==null && StringUtils.hasText(order.getWarehouseCode())) {
            var wh = warehouses.selectOne(new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<com.warehouse.module.adminops.entity.Warehouse>()
                    .eq("code",order.getWarehouseCode()));
            if (wh != null && StringUtils.hasText(wh.getSenderAddress())) {
                request.setShipperInfo(HuoMcOrderRequest.ShipperInfo.builder().shipperName(wh.getSenderName())
                        .shipperTelephone(wh.getSenderPhone()).shipperAddress1(wh.getSenderAddress())
                        .shipperPostCode(wh.getSenderPostCode()).shipperProvince(wh.getProvince()).shipperCity(wh.getCity()).build());
            }
        }
        return request;
    }

    static HuoMcOrderRequest buildRequest(PackOrder order, LogisticsChannel channel, List<PackOrderBox> boxes, HuoMcShipmentDetails details) {
        if (!StringUtils.hasText(channel.getHuomcProductCode()) || boxes.isEmpty()) {
            throw new BusinessException("缺少货满舱渠道编码或成品箱");
        }
        Map<String, PackOrderBox> byNo = new HashMap<>();
        for (PackOrderBox box : boxes) {
            if (!StringUtils.hasText(box.getBoxNo()) || box.getBoxNo().length() > 50
                    || byNo.putIfAbsent(box.getBoxNo(), box) != null) {
                throw new BusinessException("成品箱号缺失、重复或超出货满舱长度限制");
            }
        }
        var declaredBoxes = new HashSet<String>();
        List<HuoMcOrderRequest.BoxInvoice> invoices = details.items().stream().map(item -> {
            String boxNo = item.boxNo();
            if (!StringUtils.hasText(boxNo) && boxes.size() == 1) boxNo = boxes.getFirst().getBoxNo();
            PackOrderBox box = byNo.get(boxNo);
            if (box == null) throw new BusinessException("请为每条商品申报选择当前订单的成品箱");
            declaredBoxes.add(boxNo);
            return buildInvoice(order, boxes.size() == 1, box, item);
        }).toList();
        if (declaredBoxes.size() != boxes.size()) throw new BusinessException("每个成品箱至少需要一条商品申报");

        return HuoMcOrderRequest.builder()
                .productCode(channel.getHuomcProductCode())
                .shipperHawbCode(order.getOrderNo())
                .cargoTypeCode("WPX")
                .invoiceCurrencyCode(details.invoiceCurrencyCode())
                .declaredInvoiceCurrencyCode(details.declaredInvoiceCurrencyCode())
                .consigneeInfo(HuoMcOrderRequest.ConsigneeInfo.builder()
                        .consigneeName(details.receiverName())
                        .consigneeTelephone(details.receiverPhone())
                        .consigneeCountryCode(details.countryCode())
                        .consigneeProvince(details.province())
                        .consigneeCity(details.city())
                        .consigneeDistrict(details.district())
                        .consigneePostCode(details.postCode())
                        .consigneeAddress1(details.address())
                        .build())
                .shipperInfo(shipper(channel))
                .boxInvoiceList(invoices)
                .build();
    }

    private static HuoMcOrderRequest.BoxInvoice buildInvoice(PackOrder order, boolean singleBox, PackOrderBox box,
                                                           HuoMcShipmentDetails.DeclarationItem item) {
        BigDecimal gross = box.getSealedWeight();
        if (gross == null && singleBox) gross = order.getActualWeight();
        if (gross == null || gross.signum() <= 0) throw new BusinessException("成品箱缺少封箱实重");
        return HuoMcOrderRequest.BoxInvoice.builder()
                .boxNo(box.getBoxNo())
                .grossWeight(gross.doubleValue())
                .length(dimension(box.getSealedLengthCm() != null ? box.getSealedLengthCm() : singleBox ? order.getLengthCm() : null))
                .width(dimension(box.getSealedWidthCm() != null ? box.getSealedWidthCm() : singleBox ? order.getWidthCm() : null))
                .height(dimension(box.getSealedHeightCm() != null ? box.getSealedHeightCm() : singleBox ? order.getHeightCm() : null))
                .cnName(item.cnName())
                .enName(item.enName())
                .quantity(item.quantity())
                .unitPrice(item.unitPrice())
                .declaredUnitPrice(item.declaredUnitPrice())
                .toTalPrice(item.totalPrice())
                .weight(item.weight() == null ? null : item.weight().doubleValue())
                .hsCode(item.hsCode())
                .material(item.material())
                .usage(item.usage())
                .brand(item.brand())
                .batteryDescription(Boolean.TRUE.equals(item.isBattery()) ? item.batteryDescription() : null)
                .isBattery(item.isBattery())
                .isMagnet(item.isMagnet())
                .isLiquid(item.isLiquid())
                .isPowder(item.isPowder())
                .build();
    }

    public static void validateBoxDimensions(BigDecimal length, BigDecimal width, BigDecimal height) {
        dimension(length);
        dimension(width);
        dimension(height);
    }

    private static Double dimension(BigDecimal value) {
        if (value == null) return null;
        BigDecimal rounded = value.setScale(1, RoundingMode.HALF_UP);
        if (rounded.signum() <= 0 || rounded.precision() > 5) {
            throw new BusinessException("成品箱尺寸超出货满舱允许范围（cm，1 位小数）");
        }
        return rounded.doubleValue();
    }

    private static HuoMcOrderRequest.ShipperInfo shipper(LogisticsChannel channel) {
        if (!StringUtils.hasText(channel.getHuomcShipperAddress())) return null;
        return HuoMcOrderRequest.ShipperInfo.builder()
                .shipperName(channel.getHuomcShipperName())
                .shipperTelephone(channel.getHuomcShipperPhone())
                .shipperCompany(channel.getHuomcShipperCompany())
                .shipperProvince(channel.getHuomcShipperProvince())
                .shipperCity(channel.getHuomcShipperCity())
                .shipperPostCode(channel.getHuomcShipperPostCode())
                .shipperAddress1(channel.getHuomcShipperAddress())
                .build();
    }

    @Override
    public boolean cancelShipment(String waybillNo, LogisticsChannel channel) {
        return huoMcApiService.removeOrder(waybillNo);
    }
}
