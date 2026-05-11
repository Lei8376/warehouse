package com.warehouse.module.adminops.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PackageTransferRequest {
    @NotNull
    private Long parcelId;
    private Long newUserId;
    private String newCustomerCode;
    private String reason;
}
