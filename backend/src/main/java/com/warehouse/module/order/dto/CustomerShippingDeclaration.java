package com.warehouse.module.order.dto;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.warehouse.common.BusinessException;
import com.warehouse.integration.huomc.HuoMcShipmentDetails;
import com.warehouse.integration.huomc.HuoMcShipmentDetails.DeclarationItem;
import com.warehouse.module.order.entity.PackOrder;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

public record CustomerShippingDeclaration(
        @NotNull @Pattern(regexp = "[A-Z]{3}") String invoiceCurrencyCode,
        @Pattern(regexp = "[A-Z]{3}") String declaredInvoiceCurrencyCode,
        @NotEmpty @Size(max = 100) List<@NotNull @Valid ParcelDeclaration> parcels
) {
    public record ParcelDeclaration(
            @NotNull @Positive Long parcelId,
            @NotEmpty @Size(max = 200) List<@NotNull @Valid DeclarationItem> items
    ) {}

    public String write(ObjectMapper mapper) {
        try {
            return mapper.writeValueAsString(this);
        } catch (JsonProcessingException e) {
            throw new BusinessException("客户商品申报无法保存");
        }
    }

    public static CustomerShippingDeclaration read(ObjectMapper mapper, String json) {
        try {
            return mapper.readValue(json, CustomerShippingDeclaration.class);
        } catch (JsonProcessingException e) {
            throw new BusinessException("客户商品申报无法读取");
        }
    }

    public HuoMcShipmentDetails forPackedOrder(PackOrder order, Map<Long, String> boxNumbers) {
        var lines = parcels.stream().flatMap(parcel -> {
            String boxNo = boxNumbers.get(parcel.parcelId());
            if (boxNo == null) throw new BusinessException("客户申报与成品箱分配不一致，请核对打包记录");
            return parcel.items().stream().map(item -> new DeclarationItem(
                    item.cnName().strip(), item.enName().strip(), item.quantity(), item.unitPrice(),
                    item.declaredUnitPrice(), item.weight(), item.hsCode(), item.material(),
                    item.isBattery(), item.isMagnet(), item.isLiquid(), item.isPowder(),
                    item.usage(), item.brand(), item.batteryDescription(), boxNo));
        }).toList();
        return new HuoMcShipmentDetails(order.getReceiverName(), order.getReceiverPhone(), order.getReceiverCountry(),
                order.getReceiverProvince(), order.getReceiverCity(), order.getReceiverDistrict(), order.getReceiverPostCode(),
                order.getReceiverAddress(), invoiceCurrencyCode, declaredInvoiceCurrencyCode, lines);
    }
}
