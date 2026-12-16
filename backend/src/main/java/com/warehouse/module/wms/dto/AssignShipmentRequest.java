package com.warehouse.module.wms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "分配国际干线单号请求")
public class AssignShipmentRequest {

    @NotNull(message = "订单ID不能为空")
    @Schema(description = "订单ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long orderId;

    @Schema(description = "国际干线运单号（MANUAL 渠道必填；HUOMC/CHINA_POST 渠道由系统自动获取，可不填）")
    @Size(max = 64, message = "国际运单号最多 64 个字符")
    private String internationalNo;

    private java.util.Map<String, @jakarta.validation.constraints.NotBlank @Size(max = 64) String> boxTrackingNos;
    private boolean refreshOnly;

    @Schema(description = "承运商")
    @Size(max = 100, message = "承运商最多 100 个字符")
    private String carrier;

    @Schema(description = "预计到达日期（yyyy-MM-dd）")
    private String estimatedArrival;

    @Schema(description = "物流轨迹查询URL")
    private String trackingUrl;

    @Schema(description = "面单文件URL")
    private String labelUrl;

    @Schema(description = "报关文件URL")
    private String customsDocUrl;
}
