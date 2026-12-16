package com.warehouse.module.adminops.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
public class ShippingRouteSaveRequest {
    private Long id;
    private String warehouseCodes;
    private String restrictedFlags;
    private String requiredFields;
    private String transitDays;
    private String supportedNations;
    private String huomcProductCode;
    private String providerType;
    private String transferType;
    private String description;
    private BigDecimal minimumFee;
    private BigDecimal minWeightKg;
    private BigDecimal longestSideCm;
    private Integer customerVisible;

    private String routeName;
    private Long regionId;
    private Long expressId;
    private Long defaultCostChannelId;
    private BigDecimal weightLimit;
    private Integer isGroupRoute;
    private Integer isRecommended;
    private Integer sortOrder;
    private Integer enabled;
    private String pricingScope;
    private String freightCalcMode;
    private BigDecimal volumeWeightFactor;
    private String billingMethod;
    private BigDecimal roundingUnit;
    private BigDecimal firstWeightPrice;
    private Integer firstWeightGram;
    private Integer additionalGram;
    private BigDecimal additionalPrice;
    private List<RangeItem> priceRanges = new ArrayList<>();

    @Data
    public static class RangeItem {
        private Long id;
        private BigDecimal startWeight;
        private BigDecimal endWeight;
        private String type;
        private BigDecimal price;
    }
}
