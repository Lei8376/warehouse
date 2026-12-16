package com.warehouse.module.adminops.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class OutboundRequest {
    private BigDecimal pickWeight;

    /** 出库类型：PICK=拣货出库（→待打包）  MANUAL=人工出库（仅出库） */
    private String outboundType;

    /** 出库图片 base64 列表（选填） */
    private List<String> images;

    /** 备注 */
    private String remark;
}
