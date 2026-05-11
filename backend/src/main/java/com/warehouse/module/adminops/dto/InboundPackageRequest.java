package com.warehouse.module.adminops.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class InboundPackageRequest {

    /** 由 Controller 从路径参数注入，无需请求体携带 */
    private Long parcelId;

    /** 强制占用已被占用的库位（会覆盖原包裹的库位记录） */
    private Boolean forceOccupy;

    private String warehouseCode;

    private String zoneCode;

    private String shelfNo;

    private Long userId;

    private String goodsType;

    private BigDecimal weight;

    private BigDecimal length;

    private BigDecimal width;

    private BigDecimal height;

    private String inboundRemark;

    private String preReportRemark;

    private Boolean isPrint;

    private String deliveryMode;

    /** 包裹照片（base64 列表，选填，前端上传时携带） */
    private List<String> photos;
}
