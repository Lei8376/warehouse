package com.warehouse.integration.chinapost;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 中国邮政-订单交运（返回运单号）接口请求体
 * 对应接口文档第2.3节（国际邮件部分）
 */
@Data
@Builder
public class ChinaPostOrderRequest {

    // === 基本必填字段 ===
    private String createdTime;         // 订单接入时间 yyyy-MM-dd HH:mm:ss
    private String senderNo;            // 协议客户代码（ecCompanyId）
    private String mailType;            // 电商标识
    private String whCode;              // 揽收机构编号
    private String logisticsOrderNo;    // 物流订单号（我们系统的 order_no）
    private String waybillNo;           // 运单号（若使用模式一需提前获取）
    private String bizProductNo;        // 业务产品代码（001=E邮宝，002=挂号小包等）
    private Integer weight;             // 邮件重量（克）
    private Integer volume;             // 邮件体积（立方厘米）
    private Double length;              // 长（cm）
    private Double width;               // 宽（cm）
    private Double height;              // 高（cm）
    private Integer contentsTotalWeight;// 内件总重量（克）
    private Double contentsTotalValue;  // 内件总价值（美元）
    private String declareCurrCode;     // 申报币制代码（默认USD）

    // === 可选字段 ===
    private String batchNo;             // 批次号
    private String transferType;        // 交通方式：HK=航空，SLL=水陆路
    private String batteryFlag;         // 是否有电池：0=无，1=有
    private String insuranceFlag;       // 保险保价：1=基本，2=保价，3=保险
    private Double insuranceAmount;     // 保价金额（元）
    private Integer undeliveryOption;   // 不可投递时处理方式：1=放弃，2=退回，3=改投
    private Integer valuableFlag;       // 贵品标识：0=无，1=有
    private String declareSource;       // 申报信息来源：1=个人，2=企业（默认2）
    private String declareType;         // 申报类别：1=物品，2=货物（默认1）
    private String forecastshut;        // 预报关：0=无，1=有（默认0）
    private String mailSign;            // 9610标识：1=是，2=否（默认2）
    private Integer mailFlag;           // 邮件类型：0=gift，1=saleofgood，2=sample，3=document
    private String taxId;               // 收件人税号
    private String sTaxId;              // 寄件人税号/VAT账号
    private String prepaymentOfVat;     // 预缴增值税方式：0=IOSS，1=no-IOSS，2=other
    private String barcode;             // 自定义编号（客户自编号）

    // === 地址节点 ===
    private AddressNode sender;
    private AddressNode receiver;
    private List<CargoItem> items;

    @Data
    @Builder
    public static class AddressNode {
        private String name;
        private String company;
        private String postCode;
        private String phone;
        private String mobile;
        private String email;
        private String idType;
        private String idNo;
        private String nation;
        private String province;
        private String city;
        private String county;
        private String address;
        private String linker;
    }

    @Data
    @Builder
    public static class CargoItem {
        private String cargoNo;
        private String cargoName;
        private String cargoNameEn;
        private String cargoTypeName;
        private String cargoTypeNameEn;
        private String cargoOriginName;
        private String cargoLink;
        private Integer cargoQuantity;
        private Double cargoValue;
        private Double cost;
        private String cargoCurrency;
        private Integer carogoWeight;
        private String cargoDescription;
        private String cargoSerial;
        private String unit;
        private String intemsize;
    }
}
