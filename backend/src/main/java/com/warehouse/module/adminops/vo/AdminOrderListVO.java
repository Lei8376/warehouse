package com.warehouse.module.adminops.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class AdminOrderListVO {
    private boolean bookingPending;
    private Long id;
    private String orderNo;
    private String sourceType;
    private String orderType;
    private String warehouseCode;
    private String systemNo;
    private Long userId;
    private String username;
    private String nickname;
    private Long csUserId;
    private String customerName;
    private String csName;
    private String customerCode;
    private String receiverName;
    private String receiverPassport;
    private String receiverPhone;
    private String receiverAddress;
    private String receiverPostCode;
    private String receiverCountry;
    private String channelName;
    private String channelCode;
    private Integer packageCount;
    private int pickedCount;
    private Integer boxCount;
    private List<String> boxNos;
    private List<ShippingBox> shippingBoxes;
    private String providerType;
    private boolean shippingPrepared;
    private String providerWaybillNo;
    private String channelWaybillNo;
    private String huomcWaybillNo;

    public record ShippingBox(String boxNo, String trackNo, String labelUrl, boolean dispatched) {}
    private String billingMethod;
    private String pricingMethod;
    private String settlementMethod;
    private BigDecimal billingWeight;
    private BigDecimal quoteAmount;
    private BigDecimal payableAmount;
    private BigDecimal paidAmount;
    private BigDecimal balanceAmount;
    private BigDecimal finalAmount;
    private Integer payStatus;
    private Integer paymentStatus;
    private Integer printStatus;
    private Integer quoteStatus;
    private String quoteRemark;
    private String customerRemark;
    private String adminRemark;
    private String serviceSummary;
    private String mediaRequirement;
    private String status;
    private String nextStep;
    private LocalDateTime createdAt;
    private LocalDateTime pickTime;
    private LocalDateTime packTime;
    private LocalDateTime quoteTime;
    private LocalDateTime payTime;
    private LocalDateTime shipTime;
    private String internationalNo;
    private String carrier;
    private String labelUrl;
    private LocalDateTime receiveTime;
}
