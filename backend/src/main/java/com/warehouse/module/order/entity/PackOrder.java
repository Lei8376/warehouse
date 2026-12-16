package com.warehouse.module.order.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("pack_order")
public class PackOrder {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private String sourceType;
    private Long userId;
    private Long csUserId;
    private Long agentId;
    private Long channelId;
    private String huomcShipmentDetails;
    private String customerShippingDeclaration;
    private String warehouseCode;
    private String receiverName;
    private String receiverPhone;
    private String receiverPassport;
    private String receiverPostCode;
    private String receiverCountry;
    private Long receiverAddressId;
    private String receiverProvince;
    private String receiverCity;
    private String receiverDistrict;
    private String receiverAddress;
    private Integer packageCount;
    private Integer boxCount;
    private String billingMethod;
    private Integer quoteStatus;
    private LocalDateTime quotedAt;
    private Long quotedBy;
    private String quoteRemark;
    private BigDecimal payableAmount;
    private BigDecimal paidAmount;
    private BigDecimal balanceAmount;
    private BigDecimal remoteFee;
    private BigDecimal overweightFee;
    private BigDecimal oversizeFee;
    private BigDecimal extraFee;
    private BigDecimal storageFee;
    private BigDecimal inspectionFee;
    private BigDecimal orderTotalAmount;
    private BigDecimal actualQuoteAmount;
    private String customerRemark;
    private String adminRemark;
    private LocalDateTime pickTime;
    private Long pickOperator;
    private LocalDateTime quoteTime;
    private LocalDateTime shipTime;
    private LocalDateTime receiveTime;

    // 增值服务
    private Integer svcRemovePackage;
    private Integer svcReinforce;
    private Integer svcPhoto;

    // 称重计费快照
    private BigDecimal actualWeight;
    private BigDecimal volumeWeight;
    private BigDecimal billingWeight;
    private BigDecimal lengthCm;
    private BigDecimal widthCm;
    private BigDecimal heightCm;

    // 费用快照
    private BigDecimal baseFreight;
    private BigDecimal agentMarkup;
    private BigDecimal totalFreight;
    private BigDecimal valueAddedFee;
    private BigDecimal totalAmount;

    // 状态
    private Integer status;
    private Integer paymentStatus;
    private Integer printStatus;
    private String settlementMethod;
    private String pricingMethod;
    private BigDecimal quoteAmount;
    private BigDecimal finalAmount;
    private Integer payStatus;
    private Boolean bookingPending;

    public boolean canPrintShipmentLabel() {
        return Integer.valueOf(PayStatus.PAID).equals(payStatus) && status != null
                && (status == Status.PENDING_SHIP || status == Status.SHIPPED || status == Status.COMPLETED);
    }

    private LocalDateTime payTime;
    private String payTransactionId;
    private LocalDateTime packTime;
    private Long packOperator;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;

    public static class Status {
        public static final int PENDING_PICK = 10;
        public static final int PENDING_PACK = 20;
        public static final int PENDING_QUOTE = 30;
        public static final int PENDING_PAY = 40;
        public static final int PENDING_CONFIRM = 50;
        public static final int PENDING_SHIP = 60;
        public static final int SHIPPED = 70;
        public static final int COMPLETED = 80;
        public static final int OUTBOUND = 90;
        public static final int CANCELLED = 100;
        public static final int REFUNDING = 110;
        public static final int REFUNDED = 120;

        /** @deprecated 兼容旧逻辑：已支付 -> 待打包 */
        @Deprecated public static final int PAID = PENDING_PACK;
        /** @deprecated 兼容旧逻辑：打包中 -> 待发货 */
        @Deprecated public static final int PACKING = PENDING_SHIP;
    }

    public static class PayStatus {
        public static final int UNPAID = 0;
        public static final int PAID = 1;
        public static final int REFUNDED = 2;
    }

    public static class SourceType {
        public static final String USER_APPLY = "USER_APPLY";
        public static final String ADMIN_APPLY = "ADMIN_APPLY";
        public static final String ADMIN_BATCH_PICK = "ADMIN_BATCH_PICK";
        public static final String MANUAL_CREATE = "MANUAL_CREATE";
    }
}
