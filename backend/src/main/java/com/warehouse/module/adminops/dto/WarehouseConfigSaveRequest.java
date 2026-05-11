package com.warehouse.module.adminops.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class WarehouseConfigSaveRequest {
    private Long id;
    private String warehouseCode;
    private String warehouseName;
    private String zoneCode;
    private String rowNo;
    private Integer layerNo;
    private Integer slotNo;
    private BigDecimal packFee;
    private BigDecimal materialFee;
    private BigDecimal inspectionFee;
    private Integer status;
    private String remark;
}
