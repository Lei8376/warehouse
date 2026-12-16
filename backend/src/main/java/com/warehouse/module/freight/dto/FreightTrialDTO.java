package com.warehouse.module.freight.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
@Schema(description = "运费试算请求")
public class FreightTrialDTO {

    @NotBlank(message = "目的国代码不能为空")
    @Schema(description = "目的国家代码（2位，如 US / RU / DE）", example = "US")
    @jakarta.validation.constraints.Pattern(regexp = "[a-zA-Z]{2}", message = "请选择两位目的国家代码")
    private String countryCode;

    @Schema(description = "省/州", example = "California")
    private String province;

    @Schema(description = "城市", example = "Los Angeles")
    private String city;

    @Schema(description = "邮编", example = "90001")
    private String postCode;

    @NotNull(message = "重量不能为空")
    @Positive(message = "重量必须大于0")
    @Schema(description = "实际重量（KG）", example = "1.5")
    private Double weightKg;

    @Schema(description = "长（CM）", example = "30.0")
    private Double lengthCm;

    @Schema(description = "宽（CM）", example = "20.0")
    private Double widthCm;

    @Schema(description = "高（CM）", example = "15.0")
    private Double heightCm;

    @Schema(description = "是否含电池", example = "false")
    private Boolean hasBattery;

    @Schema(description = "是否含磁性物品", example = "false")
    private Boolean hasMagnet;

    @Schema(description = "是否含液体", example = "false")
    private Boolean hasLiquid;

    @Schema(description = "是否含粉末", example = "false")
    private Boolean hasPowder;

    @Schema(description = "指定运输方式代码（选填，为空则返回所有可用渠道报价）")
    private String productCode;
}
