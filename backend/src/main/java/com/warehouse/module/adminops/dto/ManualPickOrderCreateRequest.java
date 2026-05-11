package com.warehouse.module.adminops.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
public class ManualPickOrderCreateRequest {
    private Long userId;
    private String receiverName;
    private String receiverPhone;
    private String receiverAddress;
    private String receiverPassport;
    private String receiverPostCode;
    private String warehouseCode;
    private String remark;
    private List<PackageItem> packages = new ArrayList<>();

    @Data
    public static class PackageItem {
        private String trackingNo;
        private String goodsName;
        private BigDecimal itemWeight;
        private String shelfNo;
        private String remark;
    }
}
