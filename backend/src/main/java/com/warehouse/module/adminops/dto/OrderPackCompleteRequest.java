package com.warehouse.module.adminops.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class OrderPackCompleteRequest {
    private String billingMethod;
    private List<BoxItem> boxes;

    @Data
    public static class BoxItem {
        private String boxNo;
        private List<Long> itemIds;
        private String trackingNo;
        private Long boxSpecId;
        private Long routeId;
        private Long serviceFeeId;
        private Long insuranceConfigId;
        private Long channelId;
        private BigDecimal actualWeight;
        private BigDecimal weight;
        private BigDecimal lengthCm;
        private BigDecimal widthCm;
        private BigDecimal heightCm;
        private String routeName;
        private String serviceOption;
        private BigDecimal customFee;
        private BigDecimal routeFee;
        private BigDecimal operationFee;
        private BigDecimal boxFee;
        private BigDecimal insuranceFee;
        private BigDecimal totalAmount;
        private List<String> images;
        private String remark;
    }
}
