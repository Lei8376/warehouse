package com.warehouse.integration.huomc;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 货满舱创建运单请求体
 * 接口地址：POST https://vstn.huomc.com/api/Service/CreateOrder
 *
 * 字段来源：官方 API 文档（HTML 版本 Pre#1 示例）
 */
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HuoMcOrderRequest {

    /** 运输方式代码（必填，如 YSFS007，从 QueryProduct 接口获取） */
    private String productCode;

    /** 客户参考号（必填，建议使用我方订单号） */
    private String shipperHawbCode;

    /** 货物类型代码（如 BAG、BOX） */
    private String cargoTypeCode;

    /** 发票币制（如 USD） */
    private String invoiceCurrencyCode;

    /** 申报币制（如 USD） */
    private String declaredInvoiceCurrencyCode;

    /** 备注 */
    private String remark;

    /** VAT税号 */
    private String vatNumber;

    /** EORI号 */
    private String eoriNumber;

    /** 销售平台代码 */
    private String salesPlatformCode;

    /** 自建站名称 */
    private String selfWebsiteName;

    /** 销售公司 */
    private String salesCompany;

    /** 销售公司税号 */
    private String salesCompanyTaxNo;

    /** 增值服务列表 */
    private List<ExtraService> extraServiceList;

    /** 收件人信息（必填） */
    private ConsigneeInfo consigneeInfo;

    /** 进口商信息（可选） */
    private ImporterInfo importerInfo;

    /** 发件人信息（必填） */
    private ShipperInfo shipperInfo;

    /** 包裹/商品明细列表（必填） */
    private List<BoxInvoice> boxInvoiceList;

    // ======================== 内嵌类 ========================

    @Data
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ExtraService {
        /** 增值服务代码（如 CC=代收货款, BGMD=报关密度） */
        private String extraServiceCode;
        /** 增值服务值（部分服务需要填写） */
        private String extraServiceValue;
    }

    @Data
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ConsigneeInfo {
        private String consigneeName;         // 收件人姓名
        private String consigneeTelephone;    // 收件人电话
        private String consigneeCompany;      // 收件人公司
        private String consigneeProvince;     // 省/州
        private String consigneeCity;         // 城市
        private String consigneePostCode;     // 邮编
        private String consigneeEmail;        // 邮箱
        private String consigneeAddress1;     // 地址1
        private String consigneeAddress2;     // 地址2
        private String consigneeDoorplate;    // 门牌号
        private String consigneeWarehouseCode;// 仓库代码（FBA等）
        private String consigneeCountryCode;  // 国家代码（如 US、RU）
        private String consigneeDistrict;     // 区/县
        private String consigneeMoble;        // 手机
    }

    @Data
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ImporterInfo {
        private String importerName;
        private String importerTelephone;
        private String importerCompany;
        private String importerProvince;
        private String importerCity;
        private String importerPostCode;
        private String importerEmail;
        private String importerAddress1;
        private String importerDoorplate;
        private String importerWarehouseCode;
        private String importerDistrict;
        private String importerMoble;
    }

    @Data
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ShipperInfo {
        private String shipperCountryCode;  // 发件人国家代码（如 CN）
        private String shipperName;         // 发件人姓名
        private String shipperTelephone;    // 发件人电话
        private String shipperCompany;      // 发件人公司
        private String shipperProvince;     // 省
        private String shipperCity;         // 城市
        private String shipperPostCode;     // 邮编
        private String shipperEmail;        // 邮箱
        private String shipperAddress1;     // 地址
    }

    @Data
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class BoxInvoice {
        private String boxNo;               // 箱号（建议与运单号+序号组合）
        private Double length;             // 长（cm）
        private Double width;              // 宽（cm）
        private Double height;             // 高（cm）
        private Double weight;             // 重量（kg）
        private Double grossWeight;        // 毛重（kg）
        private BigDecimal quantity;          // 数量
        private BigDecimal unitPrice;          // 申报单价
        private BigDecimal declaredUnitPrice;  // 申报单价（海关）
        private BigDecimal toTalPrice;         // 总价
        private String unitCode;           // 单位代码（如 PCE=件）
        private String cnName;             // 中文品名
        private String enName;             // 英文品名
        private String material;           // 材质
        private String usage;              // 用途
        private String brand;              // 品牌
        private String spec;               // 规格
        private String asinCode;           // ASIN 编码
        private String hsCode;             // HS 编码（海关税号）
        private String imageUrl;           // 商品图片URL
        private Boolean isBattery;         // 是否含电池
        private String batteryDescription; // 电池描述
        private Boolean isMagnet;          // 是否含磁
        private Boolean isLiquid;          // 是否含液体
        private Boolean isPowder;          // 是否含粉末
        private String fbaNumber;          // FBA单号
        private String referenceID;        // 参考ID
        private String sku;                // SKU
    }
}
