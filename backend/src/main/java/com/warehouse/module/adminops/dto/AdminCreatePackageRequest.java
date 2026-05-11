package com.warehouse.module.adminops.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AdminCreatePackageRequest {

    @NotNull(message = "用户ID不能为空")
    private Long userId;

    private String trackingNo;

    private String goodsName;

    private String carrier;

    private String remark;
}
