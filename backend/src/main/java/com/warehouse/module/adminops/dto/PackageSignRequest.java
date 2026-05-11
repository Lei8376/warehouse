package com.warehouse.module.adminops.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class PackageSignRequest {
    @NotBlank
    private String trackingNo;
    private String warehouseCode;
    private String signedAt;
}
