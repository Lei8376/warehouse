package com.warehouse.module.adminops.dto;

import lombok.Data;

import java.util.List;

@Data
public class PackageOutboundModifyRequest {
    /** 目标状态：10/20/25/30/40/45/50... */
    private Integer status;
    private String shelfNo;
    private String outboundType;
    private List<String> outboundImages;
    private String outboundRemark;
    private String reason;
}
