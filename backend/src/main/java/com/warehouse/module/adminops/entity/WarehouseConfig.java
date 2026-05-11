package com.warehouse.module.adminops.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("warehouse_config")
public class WarehouseConfig {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String warehouseCode;
    private String warehouseName;
    private String zoneCode;
    private String rowNo;
    private Integer layerNo;
    private Integer slotNo;
    private String fullSlotCode;
    private BigDecimal packFee;
    private BigDecimal materialFee;
    private BigDecimal inspectionFee;
    private Integer status;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
