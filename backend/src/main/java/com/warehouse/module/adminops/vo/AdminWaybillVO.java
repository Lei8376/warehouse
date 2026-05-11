package com.warehouse.module.adminops.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class AdminWaybillVO {
    private Long id;
    private Long userId;
    private String trackingNo;
    private String systemNo;
    private String providerWaybillNo;
    private String channelWaybillNo;
    private String customerName;
    private String customerCode;
    private String customerLevel;
    private String internalRemark;
    private String receiverName;
    private String receiverNation;
    private String postCode;
    private String warehouseCode;
    private String receivingOrg;
    private String transportMode;
    private String serviceChannel;
    private Integer status;
    private LocalDateTime inTime;
    private LocalDateTime shipTime;
    private LocalDateTime signTime;
    private BigDecimal forecastWeight;
    private BigDecimal receiveWeight;
    private BigDecimal shipWeight;
    private BigDecimal chargeableWeight;
    private BigDecimal receivableAmount;
    private BigDecimal payableAmount;
    private BigDecimal profitAmount;
    private String latestTracking;
    private String masterWaybillNo;
    private String containerNo;
    private String fbaNo;
    private String vatNo;
    private Integer labelPrinted;
    private String returnType;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
