package com.warehouse.integration.provider;

import com.warehouse.integration.huomc.HuoMcApiService;
import com.warehouse.integration.huomc.HuoMcOrderRequest;
import com.warehouse.integration.huomc.HuoMcOrderResponse;
import com.warehouse.module.channel.entity.LogisticsChannel;
import com.warehouse.module.order.entity.PackOrder;
import com.warehouse.module.parcel.entity.Parcel;
import com.warehouse.module.parcel.entity.ParcelItem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 货满舱物流供应商实现
 *
 * 负责将系统内部的订单/包裹数据转换为货满舱 API 所需格式，
 * 并调用 HuoMcApiService 完成下单和获取面单。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HuoMcLogisticsProvider implements LogisticsProvider {

    private final HuoMcApiService huoMcApiService;

    @Override
    public String getProviderType() {
        return LogisticsChannel.ProviderType.HUOMC;
    }

    @Override
    public ShipmentResult submitShipment(PackOrder order,
                                          LogisticsChannel channel,
                                          List<Parcel> parcels,
                                          List<ParcelItem> items) {
        // 取第一个包裹的收件人信息（集运模式下同一订单收件人相同）
        Parcel firstParcel = parcels.get(0);

        // 构建商品明细列表（对应货满舱 boxInvoiceList）
        List<HuoMcOrderRequest.BoxInvoice> boxInvoiceList = items.stream()
                .map(item -> HuoMcOrderRequest.BoxInvoice.builder()
                        .boxNo(order.getOrderNo() + "-" + item.getId())
                        .cnName(item.getCargoName())
                        .enName(item.getCargoNameEn())
                        .quantity(item.getCargoQuantity())
                        .unitPrice(item.getCargoValue() != null ? item.getCargoValue().doubleValue() : 0.0)
                        .declaredUnitPrice(item.getCost() != null ? item.getCost().doubleValue() : 0.0)
                        .toTalPrice(item.getCost() != null && item.getCargoQuantity() != null
                                ? item.getCost().multiply(BigDecimal.valueOf(item.getCargoQuantity())).doubleValue() : 0.0)
                        .weight(item.getCarogoWeight() != null ? item.getCarogoWeight() / 1000.0 : 0.0)
                        .grossWeight(item.getCarogoWeight() != null ? item.getCarogoWeight() / 1000.0 : 0.0)
                        .hsCode(item.getCargoSerial())
                        .unitCode("PCE")
                        .isBattery(Boolean.TRUE.equals(item.getIsBattery()))
                        .isMagnet(Boolean.TRUE.equals(item.getIsMagnet()))
                        .isLiquid(Boolean.TRUE.equals(item.getIsLiquid()))
                        .isPowder(Boolean.TRUE.equals(item.getIsPowder()))
                        .batteryDescription(item.getBatteryDescription())
                        .imageUrl(item.getImageUrl())
                        .material(item.getMaterial())
                        .brand(item.getBrand())
                        .spec(item.getSpec())
                        .asinCode(item.getAsinCode())
                        // totalPrice 优先取字段值，否则自动计算
                        .toTalPrice(item.getTotalPrice() != null
                                ? item.getTotalPrice().doubleValue()
                                : (item.getCargoValue() != null && item.getCargoQuantity() != null
                                    ? item.getCargoValue().multiply(java.math.BigDecimal.valueOf(item.getCargoQuantity())).doubleValue()
                                    : 0.0))
                        .build())
                .collect(Collectors.toList());

        // 收件人信息（从包裹快照取）
        HuoMcOrderRequest.ConsigneeInfo consigneeInfo = HuoMcOrderRequest.ConsigneeInfo.builder()
                .consigneeName(firstParcel.getReceiverName())
                .consigneeTelephone(firstParcel.getReceiverMobile() != null
                        ? firstParcel.getReceiverMobile() : firstParcel.getReceiverPhone())
                .consigneeMoble(firstParcel.getReceiverMobile())
                .consigneeCompany(firstParcel.getReceiverCompany())
                .consigneeProvince(firstParcel.getReceiverProvince())
                .consigneeCity(firstParcel.getReceiverCity())
                .consigneeDistrict(firstParcel.getReceiverCounty())
                .consigneePostCode(firstParcel.getReceiverPostCode())
                .consigneeEmail(firstParcel.getReceiverEmail())
                .consigneeAddress1(firstParcel.getReceiverAddress())
                .consigneeCountryCode(firstParcel.getReceiverNation())
                .build();

        // 发件人信息（仓库地址，使用渠道配置或默认值）
        HuoMcOrderRequest.ShipperInfo shipperInfo = HuoMcOrderRequest.ShipperInfo.builder()
                .shipperCountryCode("CN")
                .shipperName(channel.getHuomcShipperName() != null ? channel.getHuomcShipperName() : "集运仓库")
                .shipperTelephone(channel.getHuomcShipperPhone() != null ? channel.getHuomcShipperPhone() : "13800000000")
                .shipperCompany(channel.getHuomcShipperCompany() != null ? channel.getHuomcShipperCompany() : "集运平台")
                .shipperProvince(channel.getHuomcShipperProvince() != null ? channel.getHuomcShipperProvince() : "广东")
                .shipperCity(channel.getHuomcShipperCity() != null ? channel.getHuomcShipperCity() : "广州")
                .shipperPostCode(channel.getHuomcShipperPostCode() != null ? channel.getHuomcShipperPostCode() : "510000")
                .shipperAddress1(channel.getHuomcShipperAddress() != null ? channel.getHuomcShipperAddress() : "仓库地址")
                .build();

        // 组装下单请求
        HuoMcOrderRequest request = HuoMcOrderRequest.builder()
                .productCode(channel.getHuomcProductCode())
                .shipperHawbCode(order.getOrderNo())
                .cargoTypeCode("BAG")
                .invoiceCurrencyCode(firstParcel.getDeclareCurrCode() != null ? firstParcel.getDeclareCurrCode() : "USD")
                .declaredInvoiceCurrencyCode(firstParcel.getDeclareCurrCode() != null ? firstParcel.getDeclareCurrCode() : "USD")
                .consigneeInfo(consigneeInfo)
                .shipperInfo(shipperInfo)
                .boxInvoiceList(boxInvoiceList)
                .build();

        // 调用货满舱 API 下单
        HuoMcOrderResponse.CreateOrderData result = huoMcApiService.createOrder(request);

        // 获取面单 URL
        String labelUrl = null;
        try {
            labelUrl = huoMcApiService.getLabelUrl(order.getOrderNo());
        } catch (Exception e) {
            log.warn("货满舱获取面单 URL 失败（不阻断发货）: {}", e.getMessage());
        }

        return ShipmentResult.builder()
                .ourOrderNo(order.getOrderNo())
                .providerWaybillNo(result.getServerHawbCode())
                .channelWaybillNo(result.getChannelHawbCode())
                .labelUrl(labelUrl)
                .providerType(LogisticsChannel.ProviderType.HUOMC)
                .build();
    }

    @Override
    public boolean cancelShipment(String waybillNo, LogisticsChannel channel) {
        return huoMcApiService.removeOrder(waybillNo);
    }
}
