package com.warehouse.module.adminops.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class OrderPickUpdateRequest {
    private Long itemId;
    private Long userId;
    private String customerCode;
    private String receiverName;
    private String receiverPhone;
    private String receiverAddress;
    private String receiverPassport;
    private String receiverPostCode;
    private String warehouseCode;
    private String trackingNo;
    private String goodsName;
    private BigDecimal itemWeight;
    private String shelfNo;
    private String remark;
}
