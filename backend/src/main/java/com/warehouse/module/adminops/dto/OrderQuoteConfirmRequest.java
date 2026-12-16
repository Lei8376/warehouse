package com.warehouse.module.adminops.dto;

import com.warehouse.integration.huomc.HuoMcShipmentDetails;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class OrderQuoteConfirmRequest {
    private Long channelId;
    private HuoMcShipmentDetails shipmentDetails;
    private String billingMethod;
    private BigDecimal remoteFee;
    private BigDecimal overweightFee;
    private BigDecimal oversizeFee;
    private BigDecimal extraFee;
    private BigDecimal storageFee;
    private BigDecimal inspectionFee;
    private BigDecimal actualQuoteAmount;
    private String quoteRemark;
    private List<BoxEditItem> boxes;
    private List<CustomFeeItem> customFees;

    @Data
    public static class CustomFeeItem {
        private String feeType;
        private String feeName;
        private String feeNameEn;
        private BigDecimal amount;
        private String remark;
    }

    @Data
    public static class BoxEditItem {
        private Long id;
        private String boxNo;
        private String trackingNo;
        private Long boxSpecId;
        private Long routeId;
        private Long serviceFeeId;
        private Long insuranceConfigId;
        private BigDecimal actualWeight;
        private BigDecimal weight;
        private BigDecimal lengthCm;
        private BigDecimal widthCm;
        private BigDecimal heightCm;
        private String serviceOption;
        private BigDecimal routeFee;
        private BigDecimal operationFee;
        private BigDecimal boxFee;
        private BigDecimal insuranceFee;
        private BigDecimal customFee;
        private BigDecimal totalAmount;
        private List<BoxItem> boxItems;
        private List<String> images;
        private String remark;
    }

    @Data
    public static class BoxItem {
        private BigDecimal weight;
        private BigDecimal lengthCm;
        private BigDecimal widthCm;
        private BigDecimal heightCm;
    }
}
