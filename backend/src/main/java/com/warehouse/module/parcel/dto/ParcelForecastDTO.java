package com.warehouse.module.parcel.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Schema(description = "包裹预报请求")
public class ParcelForecastDTO {

    // ===== 基本信息 =====

    @NotBlank(message = "快递单号不能为空")
    @Schema(description = "国内快递单号", requiredMode = Schema.RequiredMode.REQUIRED)
    @Size(max = 64, message = "快递单号最多 64 个字符")
    private String trackingNo;

    @Size(max = 32, message = "库位编号最多 32 个字符")
    private String preferredSlotCode;

    @Schema(description = "国内快递公司（如：顺丰、韵达）")
    @Size(max = 50, message = "快递公司名称最多 50 个字符")
    private String carrier;

    @Schema(description = "物品名称（可选，预报阶段可不填）")
    @Size(max = 255, message = "物品名称最多 255 个字符")
    private String goodsName;

    @DecimalMin(value = "0", message = "申报价值不能为负数")
    @Schema(description = "申报总价值（元，内部汇总用）")
    @Digits(integer = 8, fraction = 2, message = "申报价值最多八位整数和两位小数")
    private BigDecimal declaredValue;

    @Min(value = 1, message = "件数不能小于1")
    @Schema(description = "件数")
    private Integer quantity;

    @Schema(description = "用户备注")
    @Size(max = 500, message = "备注最多 500 个字符")
    private String remark;

    // ===== 收件人信息（对应邮政接口 receiver 节点） =====

    @Schema(description = "使用已保存的地址簿ID（填写后下方收件人字段可不填）")
    private Long addressId;

    @Schema(description = "收件人姓名", requiredMode = Schema.RequiredMode.REQUIRED)
    private String receiverName;

    @Schema(description = "收件人公司")
    private String receiverCompany;

    @Schema(description = "收件人联系人")
    private String receiverLinker;

    @Schema(description = "收件人手机号")
    private String receiverMobile;

    @Schema(description = "收件人固定电话（含区号）")
    private String receiverPhone;

    @Schema(description = "收件人邮箱")
    private String receiverEmail;

    @Schema(description = "收件国家代码（万国邮联2位大写，如US/RU/GB/AU）")
    private String receiverNation;

    @Schema(description = "收件省/州")
    private String receiverProvince;

    @Schema(description = "收件城市")
    private String receiverCity;

    @Schema(description = "收件区/县")
    private String receiverCounty;

    @Schema(description = "收件详细地址")
    private String receiverAddress;

    @Schema(description = "收件邮政编码")
    private String receiverPostCode;

    @Schema(description = "收件人税号（部分国家必填，如巴西CPF、欧盟VAT）")
    private String receiverTaxId;

    // ===== 清关申报信息 =====

    @Schema(description = "是否有电池：0=无，1=有（影响邮政路线选择）")
    private Integer batteryFlag;

    @Schema(description = "邮件类型：0=礼品，1=商品，2=样品，3=文件（默认0）")
    private Integer mailFlag;

    @Schema(description = "预缴增值税方式：0=IOSS，1=no-IOSS，2=other（发欧盟时用）")
    private String prepaymentOfVat;

    @Schema(description = "贵重物品标识：0=无，1=有")
    private Integer valuableFlag;

    @Schema(description = "不可投递时处理方式：1=放弃，2=退回寄件人（默认），3=改投其他地址")
    private Integer undeliveryOption;

    @Schema(description = "申报信息来源：1=个人申报，2=企业申报（默认2）")
    private String declareSource;

    @Schema(description = "申报类别：1=物品，2=货物（默认1）")
    private String declareType;

    @Schema(description = "申报币制代码（如USD/CNY，默认USD）")
    private String declareCurrCode;

    // ===== 商品明细列表（对应邮政接口 items/item 节点） =====

    @Schema(description = "商品明细列表（可选，后续申请打包再完善）")
    private List<ParcelItemDTO> items;
}
