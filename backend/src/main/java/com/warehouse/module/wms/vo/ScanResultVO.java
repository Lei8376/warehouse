package com.warehouse.module.wms.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@Schema(description = "扫码入库结果")
public class ScanResultVO {

    @Schema(description = "包裹ID")
    private Long parcelId;

    @Schema(description = "快递单号")
    private String trackingNo;

    @Schema(description = "系统单号")
    private String systemNo;

    @Schema(description = "归属用户名")
    private String username;

    @Schema(description = "归属用户真实姓名")
    private String realName;

    @Schema(description = "货代名称")
    private String agentName;

    @Schema(description = "物品名称")
    private String goodsName;

    @Schema(description = "申报价值")
    private BigDecimal declaredValue;

    @Schema(description = "客户代码")
    private String customerCode;

    @Schema(description = "货架位")
    private String shelfNo;

    @Schema(description = "入库时间")
    private LocalDateTime inTime;

    @Schema(description = "是否异常件")
    private Boolean isAbnormal;

    @Schema(description = "操作结果消息")
    private String message;
}
