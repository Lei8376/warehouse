package com.warehouse.module.adminops.dto;

import lombok.Data;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

@Data
public class InboundPackageRequest {

    /** 由 Controller 从路径参数注入，无需请求体携带 */
    private Long parcelId;

    @Size(max = 32, message = "字段长度不能超过 32 个字符")
    @NotBlank(message = "请选择仓库")
    private String warehouseCode;

    private String zoneCode;

    @Size(max = 32, message = "字段长度不能超过 32 个字符")
    @NotBlank(message = "请选择库位")
    private String shelfNo;

    private Long userId;

    @Size(max = 255, message = "字段长度不能超过 255 个字符")
    private String goodsType;

    @NotNull(message = "请填写入库实重")
    @DecimalMin(value = "0", inclusive = false, message = "入库实重必须大于零")
    @Digits(integer = 5, fraction = 3, message = "入库实重最多为 99999.999 kg，保留三位小数")
    private BigDecimal weight;

    private BigDecimal length;

    private BigDecimal width;

    private BigDecimal height;

    @Size(max = 500, message = "字段长度不能超过 500 个字符")
    private String inboundRemark;

    @Size(max = 500, message = "字段长度不能超过 500 个字符")
    private String preReportRemark;

    private Boolean isPrint;

    private String deliveryMode;

    /** 包裹照片（base64 列表，入库必填） */
    @NotEmpty(message = "请拍摄入库包裹和面单")

    @Size(max = 8, message = "单件包裹最多上传 8 张入库照片")
    private List<String> photos;
}
