package com.warehouse.module.channel.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("logistics_channel")
@Schema(description = "物流渠道")
public class LogisticsChannel {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String warehouseCodes;
    private String restrictedFlags;
    private String requiredFields;
    private String transitDays;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal minWeightKg;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal longestSideCm;
    private Integer customerVisible;
    private Integer archived;


    @Schema(description = "渠道名称（展示用，如：中邮小包挂号）")
    private String name;

    @Schema(description = "渠道代码（系统内唯一标识）")
    private String code;

    @Schema(description = "体积重除数（cm³/kg，默认6000）")
    private Integer volumeDivisor;

    @Schema(description = "渠道说明")
    private String description;

    @Schema(description = "状态：1=启用, 0=停用")
    private Integer status;

    @Schema(description = "排序权重")
    private Integer sortOrder;

    // ===== 中国邮政接口对接字段 =====

    @Schema(description = "渠道提供商类型：CHINA_POST=中国邮政, MANUAL=手工，可扩展其他供应商")
    private String providerType;

    @Schema(description = "中邮业务产品代码（biz_product_no，如001=E邮宝，002=挂号小包）")
    private String postBizProductNo;

    @Schema(description = "中邮电商标识（mailType，对接时由中邮API注册）")
    private String postMailType;

    @Schema(description = "中邮协议客户号（ecCompanyId，如90000003465705）")
    private String postEcCompanyId;

    @Schema(description = "中邮API密钥（用于MD5签名）")
    @com.fasterxml.jackson.annotation.JsonIgnore
    private String postApiSecret;

    @Schema(description = "中邮揽收机构编号（wh_code，如10000030）")
    private String postWhCode;

    @Schema(description = "交通方式：HK=航空，SLL=水陆路（影响运费）")
    private String transferType;

    @Schema(description = "最大重量限制（kg）")
    private BigDecimal maxWeightKg;

    @Schema(description = "最大材积限制（cm³）")
    private BigDecimal maxVolumeSize;

    @Schema(description = "支持目的地国家列表（JSON数组，如[\"US\",\"RU\"]，空表示不限）")
    private String supportedNations;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;

    // ===== 货满舱（维斯特诺）接口对接字段 =====

    @Schema(description = "货满舱运输方式代码（productCode，从货满舱 QueryProduct 接口获取，如 YSFS007）")
    private String huomcProductCode;

    @Schema(description = "货满舱发件人姓名（仓库名称）")
    private String huomcShipperName;

    @Schema(description = "货满舱发件人电话")
    private String huomcShipperPhone;

    @Schema(description = "货满舱发件人公司名")
    private String huomcShipperCompany;

    @Schema(description = "货满舱发件人省份（如：广东）")
    private String huomcShipperProvince;

    @Schema(description = "货满舱发件人城市（如：广州）")
    private String huomcShipperCity;

    @Schema(description = "货满舱发件人邮编")
    private String huomcShipperPostCode;

    @Schema(description = "货满舱发件人详细地址")
    private String huomcShipperAddress;

    public static class ProviderType {
        public static final String CHINA_POST = "CHINA_POST";
        /** 货满舱（维斯特诺）第三方物流聚合平台 */
        public static final String HUOMC = "HUOMC";
        public static final String MANUAL = "MANUAL";
    }
}
