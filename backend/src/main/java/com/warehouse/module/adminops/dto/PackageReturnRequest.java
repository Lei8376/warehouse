package com.warehouse.module.adminops.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PackageReturnRequest {
    @NotNull
    private Long parcelId;
    private String reservationNo;
    private String returnAddress;
    private String remark;
}
