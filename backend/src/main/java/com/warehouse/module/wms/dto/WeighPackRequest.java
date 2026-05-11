package com.warehouse.module.wms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "称重打包请求（触发计费快照）")
public class WeighPackRequest {

    @NotNull(message = "订单ID不能为空")
    @Schema(description = "订单ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long orderId;

    @NotNull(message = "实际重量不能为空")
    @DecimalMin(value = "0.001", message = "重量必须大于0")
    @Schema(description = "实际重量（kg）", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal actualWeight;

    @NotNull(message = "长度不能为空")
    @Schema(description = "包裹长度（cm）", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal lengthCm;

    @NotNull(message = "宽度不能为空")
    @Schema(description = "包裹宽度（cm）", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal widthCm;

    @NotNull(message = "高度不能为空")
    @Schema(description = "包裹高度（cm）", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal heightCm;

    @Schema(description = "称重视频URL")
    private String weightVideoUrl;

    @Schema(description = "包裹照片URL列表（逗号分隔）")
    private String photoUrls;
}
