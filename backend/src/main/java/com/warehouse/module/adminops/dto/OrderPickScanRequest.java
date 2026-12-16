package com.warehouse.module.adminops.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class OrderPickScanRequest {
    @NotBlank(message = "请输入快递单号")
    private String trackingNo;
    private BigDecimal pickWeight;
    private List<String> images;
    private List<String> cameraImages;
    private String remark;
}
