package com.warehouse.module.adminops.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public record StockActionRequest(
        @NotNull Action action,
        @NotEmpty @Size(max = 100) List<@NotNull @Valid PackageTarget> packages,
        Long customerId,
        @Size(max = 255) String goodsName,
        @Size(max = 255) String internalRemark,
        LocalDateTime inTime,
        @Size(max = 255) String reason,
        @Size(max = 50) String abnormalType,
        @Size(max = 500) String abnormalDescription
) {
    public enum Action { REMOVE, MOVE, ASSIGN, EDIT, UPDATE_DETAILS }
    public record PackageTarget(@NotNull Long id, Long slotId) {}
}
