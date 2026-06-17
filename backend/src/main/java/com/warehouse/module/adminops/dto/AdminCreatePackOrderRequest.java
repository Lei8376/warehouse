package com.warehouse.module.adminops.dto;

import lombok.Data;

import java.util.List;

@Data
public class AdminCreatePackOrderRequest {
    private Long userId;
    private List<Long> parcelIds;
    private Long addressId;
    private Long routeId;
    private String remark;
}
