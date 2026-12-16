package com.warehouse.integration.huomc;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.List;

/**
 * 货满舱 API 通用响应结构
 *
 * 官方文档响应格式：
 * {
 *   "errors": null,
 *   "status": 200,
 *   "success": true,
 *   "msg": "success",
 *   "data": object
 * }
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class HuoMcOrderResponse {

    private Object errors;
    private Integer status;
    private Boolean success;
    private String msg;

    /**
     * 创建运单成功后的 data 结构
     */
    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CreateOrderData {
        /** 客户参考号（与请求中的 shipperHawbCode 一致） */
        private String shipperHawbCode;
        /** 货满舱系统运单号 */
        private String serverHawbCode;
        /** 末端渠道运单号（如中邮、顺丰的真实运单号） */
        private String channelHawbCode;
        /** 包裹列表 */
        @JsonAlias({"HMCHawbCode", "hMCHawbCode"})
        private String hmcHawbCode;
        @JsonAlias({"Packages", "packages"})
        private List<PackageInfo> packagesList;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PackageInfo {
        private String boxNo;
        private String trackNo;
        /** 面单 URL 或 Base64（部分接口直接返回） */
        private String label;
    }

    /**
     * 查询运单轨迹的 data 结构
     */
    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TrackingData {
        private String shipperHawbCode;
        private String destinationCountry;
        private String trackNo;
        private String podFileUrl;
        private List<TrackEvent> trackList;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TrackEvent {
        private String trackTime;
        private String trackArea;
        private String trackContent;
        @JsonAlias("TrackStatus")
        private String trackStatus;
        @JsonAlias("TrackStatusCode")
        private String trackStatusCode;
    }

    /**
     * 费用试算的 data 结构
     */
    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TrialFeeData {
        private String productCode;
        private String productName;
        private String productAging;        // 时效（如 1-2 天）
        private String productRemark;
        private Double freightAmount;       // 运费
        private String freightCurrencyCode; // 运费币种
        private List<OtherFee> otherFee;
        private Double totalAmount;         // 合计
        private Double unitPrice;           // 单价
        private Double chargeValue;         // 计费重量值
        private String chargeUnit;          // 计费单位（KG）
        private Integer volumeCoefficient;  // 体积系数
        private String formula;             // 计费公式说明
        private java.math.BigDecimal chargeVolumeRate;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class OtherFee {
        private String feeKindName;
        private Double amount;
        private String currencyCode;
        private Integer feeKindID;
    }

    /**
     * 查询运输方式的 data 结构
     */
    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ProductData {
        private String productName;
        private String productCode;
        private String remark;
    }
}
