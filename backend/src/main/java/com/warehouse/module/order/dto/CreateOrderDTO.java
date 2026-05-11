package com.warehouse.module.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Schema(description = "创建打包订单请求")
public class CreateOrderDTO {

    @NotEmpty(message = "请至少选择一个包裹")
    @Schema(description = "选中的包裹ID列表（多包裹合并）", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Long> parcelIds;

    @Schema(description = "地址簿ID（优先使用该地址填充收件信息）")
    private Long addressId;

    @Schema(description = "物流渠道ID，可为空（后台后选渠道）")
    private Long channelId;

    @Schema(description = "收件人姓名")
    private String receiverName;

    @Schema(description = "收件人电话")
    private String receiverPhone;

    @Schema(description = "收件人护照")
    private String receiverPassport;

    @Schema(description = "收件人邮编")
    private String receiverPostCode;

    @Schema(description = "收件国家")
    private String receiverCountry;

    @Schema(description = "收件省/州")
    private String receiverProvince;

    @Schema(description = "收件城市")
    private String receiverCity;

    @Schema(description = "收件地址")
    private String receiverAddress;

    @Schema(description = "申报价值")
    private BigDecimal declaredValue;

    @Schema(description = "包裹备注")
    private String remark;

    @Schema(description = "是否去外包装")
    private Boolean svcRemovePackage = false;

    @Schema(description = "是否加固")
    private Boolean svcReinforce = false;

    @Schema(description = "是否拍照")
    private Boolean svcPhoto = false;
}
