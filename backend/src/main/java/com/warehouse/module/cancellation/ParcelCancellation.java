package com.warehouse.module.cancellation;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("parcel_cancellation")
public class ParcelCancellation {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long parcelId;
    private Long userId;
    private Long orderId;
    private String orderNo;
    private String trackingNo;
    private String warehouseCode;
    @TableField(exist = false)
    private String customerName;
    private String boxNo;
    private String stage;
    private String action;
    private String status;
    private String recipient;
    private String phone;
    private String address;
    private BigDecimal freight;
    private String paymentReference;
    private String customerPaymentReference;
    private LocalDateTime paidAt;
    private String returnTrackingNo;
    private String repackNo;
    private LocalDateTime removedAt;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    private Long operatorId;
}
