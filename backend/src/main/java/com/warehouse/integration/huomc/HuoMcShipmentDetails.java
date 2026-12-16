package com.warehouse.integration.huomc;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.warehouse.common.BusinessException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public record HuoMcShipmentDetails(
        @NotBlank(message = "请填写收件人姓名") @Size(max = 100) String receiverName,
        @NotBlank(message = "请填写收件电话") @Size(max = 30) String receiverPhone,
        @NotBlank(message = "请填写收件国家") @Pattern(regexp = "[A-Z]{2}", message = "收件国家须填写两位大写国家码") String countryCode,
        @Size(max = 200) String province,
        @Size(max = 200) String city,
        @Size(max = 200) String district,
        @Size(max = 20) String postCode,
        @NotBlank(message = "请填写收件详细地址") @Size(max = 200) String address,
        @NotBlank(message = "请填写申报币种") @Pattern(regexp = "[A-Z]{3}", message = "申报币种须填写三位大写币种码") String invoiceCurrencyCode,
        @Pattern(regexp = "[A-Z]{3}", message = "出口申报币种须填写三位大写币种码") String declaredInvoiceCurrencyCode,
        @NotEmpty(message = "请至少填写一项商品申报") @Size(max = 200)
        List<@NotNull @Valid DeclarationItem> items
) {
    public record DeclarationItem(
            @NotBlank(message = "请填写中文品名") @Size(max = 100) String cnName,
            @NotBlank(message = "请填写英文品名") @Size(max = 100) String enName,
            @NotNull(message = "请填写商品数量") @DecimalMin(value = "0", inclusive = false)
            @Digits(integer = 11, fraction = 2) BigDecimal quantity,
            @NotNull(message = "请填写申报单价") @DecimalMin("0") @Digits(integer = 9, fraction = 3) BigDecimal unitPrice,
            @NotNull(message = "请填写出口申报单价") @DecimalMin("0") @Digits(integer = 9, fraction = 3) BigDecimal declaredUnitPrice,
            @DecimalMin(value = "0", inclusive = false) @Digits(integer = 11, fraction = 2) BigDecimal weight,
            @Size(max = 30) String hsCode,
            @Size(max = 150) String material,
            Boolean isBattery,
            Boolean isMagnet,
            Boolean isLiquid,
            Boolean isPowder,
            @Size(max = 150) String usage,
            @Size(max = 150) String brand,
            @Size(max = 100) String batteryDescription,
            @Size(max = 50) String boxNo
    ) {
        public BigDecimal totalPrice() {
            return unitPrice.multiply(quantity).setScale(3, RoundingMode.HALF_UP);
        }
    }

    public static HuoMcShipmentDetails read(ObjectMapper mapper, String json) {
        if (json == null || json.isBlank()) return null;
        try {
            return mapper.readValue(json, HuoMcShipmentDetails.class);
        } catch (JsonProcessingException e) {
            throw new BusinessException("订单申报资料无法读取");
        }
    }

    public String write(ObjectMapper mapper) {
        try {
            return mapper.writeValueAsString(this);
        } catch (JsonProcessingException e) {
            throw new BusinessException("订单申报资料无法保存");
        }
    }
}
