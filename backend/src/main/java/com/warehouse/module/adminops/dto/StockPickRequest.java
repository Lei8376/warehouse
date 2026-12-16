package com.warehouse.module.adminops.dto;

import com.warehouse.module.address.dto.AddressDTO;
import com.warehouse.module.order.dto.CustomerShippingDeclaration;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record StockPickRequest(
        @NotEmpty @Size(max = 100) List<@NotNull @Positive Long> parcelIds,
        @NotNull @Positive Long customerId,
        @NotNull(message = "请选择运输线路") @Positive Long channelId,
        @NotNull(message = "请填写商品申报") @Valid CustomerShippingDeclaration declaration,
        @Positive Long addressId,
        @Valid AddressDTO newAddress
) {
}
