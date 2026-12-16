package com.warehouse.module.adminops.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class AdminPackageVO {
    private Long id;
    private Long userId;
    private String trackingNo;
    private String systemNo;
    private String customerName;
    private String customerCode;
    private String customerLevel;
    private String userRole;
    private String customerRemark;
    private String chineseName;
    private String goodsType;
    private String warehouseCode;
    private String shelfNo;
    private String preferredSlotCode;
    private String channelWaybillNo;
    private Integer status;
    private Integer isAbnormal;
    private String abnormalType;
    private String abnormalRemark;
    private String statusLabel;
    private BigDecimal receivedWeight;
    private BigDecimal forecastWeight;
    private String remark;
    private String internalRemark;
    private LocalDateTime reportedAt;
    private LocalDateTime signTime;
    private LocalDateTime inTime;
    private LocalDateTime outTime;
    private String outboundType;
    private LocalDateTime outboundTime;
    private String outboundImages;
    private String outboundRemark;
    private String deliveryMode;
    private String carrier;
    private String goodsName;
}
