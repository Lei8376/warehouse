package com.warehouse.module.parcel.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("parcel")
@Schema(description = "包裹实体")
public class Parcel {

    @TableId(type = IdType.AUTO)
    private Long id;

    @Schema(description = "归属用户ID")
    private Long userId;

    @Schema(description = "货代ID（强关联，不可篡改）")
    private Long agentId;

    @Schema(description = "客户代码（冗余）")
    private String customerCode;

    @Schema(description = "客户等级")
    private String customerLevel;

    @Schema(description = "国内快递单号")
    private String trackingNo;

    @Schema(description = "系统单号")
    private String systemNo;

    @Schema(description = "国内快递公司")
    private String carrier;

    @Schema(description = "物品名称（内部展示用）")
    private String goodsName;

    @Schema(description = "申报总价值（内部汇总用）")
    private BigDecimal declaredValue;

    @Schema(description = "件数")
    private Integer quantity;

    @Schema(description = "货架位")
    private String shelfNo;
    private String preferredSlotCode;

    @Schema(description = "仓库代码")
    private String warehouseCode;

    @Schema(description = "状态：10=待入库, 20=已入库, 30=待打包, 40=打包中, 50=已发货")
    private Integer status;

    @Schema(description = "运输方式")
    private String transportMode;

    @Schema(description = "服务渠道")
    private String serviceChannel;

    @Schema(description = "收货机构")
    private String receivingOrg;

    @Schema(description = "入库时间")
    private LocalDateTime inTime;

    @Schema(description = "入库操作员")
    private Long inOperator;

    @Schema(description = "是否异常件")
    private Integer isAbnormal;

    @Schema(description = "异常类型：PROHIBITED/UNCLAIMED/OTHER")
    private String abnormalType;

    @Schema(description = "异常备注")
    private String abnormalRemark;

    @Schema(description = "关联异常工单ID")
    private Long abnormalTicketId;

    @Schema(description = "包裹照片URL列表（JSON数组）")
    private String photoUrls;

    @Schema(description = "称重视频URL")
    private String weightVideo;

    @Schema(description = "用户备注")
    private String remark;

    @Schema(description = "内部备注")
    private String internalRemark;

    @Schema(description = "预报实重（kg）")
    private BigDecimal forecastWeight;

    @Schema(description = "收货实重（kg）")
    private BigDecimal receiveWeight;

    @Schema(description = "包裹长(cm)")
    private BigDecimal lengthCm;

    @Schema(description = "包裹宽(cm)")
    private BigDecimal widthCm;

    @Schema(description = "包裹高(cm)")
    private BigDecimal heightCm;

    @Schema(description = "入库图片JSON数组")
    private String inboundImages;

    @Schema(description = "出货实重（kg）")
    private BigDecimal shipWeight;

    @Schema(description = "计费重量（kg）")
    private BigDecimal chargeableWeight;

    @Schema(description = "收货立方")
    private BigDecimal receiveVolume;

    @Schema(description = "出货立方")
    private BigDecimal shipVolume;

    @Schema(description = "服务商单号")
    private String providerWaybillNo;

    @Schema(description = "渠道转单号")
    private String channelWaybillNo;

    @Schema(description = "主单号")
    private String masterWaybillNo;

    @Schema(description = "FBA单号")
    private String fbaNo;

    @Schema(description = "VAT号")
    private String vatNo;

    @Schema(description = "集装箱/柜号")
    private String containerNo;

    @Schema(description = "额外服务")
    private String extraService;

    @Schema(description = "应收金额")
    private BigDecimal receivableAmount;

    @Schema(description = "应付金额")
    private BigDecimal payableAmount;

    @Schema(description = "利润")
    private BigDecimal profitAmount;

    @Schema(description = "标签打印状态")
    private Integer labelPrinted;

    @Schema(description = "退件类型")
    private String returnType;

    // ===== 收件人快照（预报时写入，用于面单生成和清关申报） =====

    @Schema(description = "收件人姓名")
    private String receiverName;

    @Schema(description = "收件人公司")
    private String receiverCompany;

    @Schema(description = "收件人联系人")
    private String receiverLinker;

    @Schema(description = "收件人手机号")
    private String receiverMobile;

    @Schema(description = "收件人固话")
    private String receiverPhone;

    @Schema(description = "收件人邮箱")
    private String receiverEmail;

    @Schema(description = "目的国代码（万国邮联2位，如US/RU）")
    private String receiverNation;

    @Schema(description = "目的省/州")
    private String receiverProvince;

    @Schema(description = "目的城市")
    private String receiverCity;

    @Schema(description = "目的区/县")
    private String receiverCounty;

    @Schema(description = "目的详细地址")
    private String receiverAddress;

    @Schema(description = "目的邮编")
    private String receiverPostCode;

    @Schema(description = "收件人税号（巴西CPF/欧盟VAT等）")
    private String receiverTaxId;

    // ===== 清关申报字段（对应中国邮政接口字段） =====

    @Schema(description = "是否有电池：0=无，1=有")
    private Integer batteryFlag;

    @Schema(description = "邮件类型：0=gift，1=saleofgood，2=sample，3=document")
    private Integer mailFlag;

    @Schema(description = "预缴增值税方式：0=IOSS，1=no-IOSS，2=other")
    private String prepaymentOfVat;

    @Schema(description = "贵重物品标识：0=无，1=有")
    private Integer valuableFlag;

    @Schema(description = "不可投递时处理：1=放弃，2=退回（默认），3=改投")
    private Integer undeliveryOption;

    @Schema(description = "申报信息来源：1=个人，2=企业")
    private String declareSource;

    @Schema(description = "申报类别：1=物品，2=货物")
    private String declareType;

    @Schema(description = "申报币制代码（如USD）")
    private String declareCurrCode;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @Schema(description = "签收时间")
    private LocalDateTime signTime;

    @TableLogic
    private Integer deleted;

    @Schema(description = "出库类型: PICK=拣货出库 MANUAL=人工出库")
    private String outboundType;

    @Schema(description = "出库时间")
    private LocalDateTime outboundTime;

    @Schema(description = "出库图片JSON数组")
    private String outboundImages;

    @Schema(description = "出库备注")
    private String outboundRemark;

    @Schema(description = "出库操作员")
    private Long outboundOperator;

    private String repackNo;

    @com.fasterxml.jackson.annotation.JsonIgnore
    public String getWorkTrackingNo() {
        return repackNo == null ? trackingNo : repackNo;
    }

    public static class Status {
        public static final int RETURN_PENDING = 26;
        public static final int RESTOCK_PENDING = 29;
        public static final int PENDING_SIGN  = 5;
        public static final int PENDING_IN    = 10;
        public static final int IN_STOCK      = 20;
        /** 待拣货（用户或管理端提交拣货请求，包裹仍在货架） */
        public static final int PENDING_PICK  = 25;
        /** 已拣货（已下架但未完成打包，保留中间态） */
        public static final int PICKED        = 28;
        /** 待打包（已从货架取出，进入打包流程） */
        public static final int PENDING_PACK  = 30;
        /** 已打包 */
        public static final int PACKED        = 40;
        /** @deprecated 使用 PACKED */
        @Deprecated public static final int PACKING = PACKED;
        /** 人工出库（直接出库，不走打包流程） */
        public static final int OUT_STOCK     = 45;
        public static final int SHIPPED       = 50;
        public static final int RETURNED      = 60;
        public static final int CANCELLED     = 70;
    }
}
