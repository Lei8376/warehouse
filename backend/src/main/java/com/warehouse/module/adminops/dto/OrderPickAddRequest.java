package com.warehouse.module.adminops.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class OrderPickAddRequest {
    @NotBlank(message = "请输入包裹单号")
    private String trackingNo;
}
