package com.warehouse.module.adminops.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class OrderPickDetailVO {
    private Long orderId;
    private String orderNo;
    private boolean singleBox;
    private boolean packPhotoRequired;
    private Long userId;
    private String customerCode;
    private String warehouseCode;
    private String receiverName;
    private String receiverPhone;
    private String receiverPostCode;
    private String receiverPassport;
    private String receiverAddress;
    private List<PickItem> items;

    @Data
    public static class PickItem {
        private Long itemId;
        private Long parcelId;
        private String trackingNo;
        private String goodsName;
        private Object itemWeight;
        private BigDecimal pickWeight;
        private String shelfNo;
        private String remark;
        private Integer pickStatus;
        private boolean hasOutboundPhoto;
        private LocalDateTime pickedAt;
    }
}
