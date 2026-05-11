package com.warehouse.module.wms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "扫码入库请求")
public class ScanInStockRequest {

    @NotBlank(message = "快递单号不能为空")
    @Schema(description = "国内快递单号", requiredMode = Schema.RequiredMode.REQUIRED)
    private String trackingNo;

    @Schema(description = "货架位编号")
    private String shelfNo;

    @Schema(description = "仓库代码")
    private String warehouseCode;

    @DecimalMin(value = "0.001", message = "收货重量必须大于0")
    @Schema(description = "收货重量（kg）")
    private BigDecimal receiveWeight;

    @Schema(description = "内部备注")
    private String internalRemark;

    @Schema(description = "是否标记为异常件")
    private Boolean isAbnormal = false;

    @Schema(description = "异常类型：PROHIBITED=违禁品, UNCLAIMED=无主包裹, OTHER=其他")
    private String abnormalType;

    @Schema(description = "异常备注")
    private String abnormalRemark;
}
