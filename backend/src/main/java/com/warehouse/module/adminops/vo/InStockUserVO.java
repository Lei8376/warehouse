package com.warehouse.module.adminops.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class InStockUserVO {
    private Long userId;
    private String username;
    private String customerCode;
    private String phone;
    private Integer availableParcelCount;
    private BigDecimal totalWeight;
    private LocalDateTime firstInTime;
    private LocalDateTime lastInTime;
    private String warehouseSummary;
    private String shelfSummary;
    private String remark;
}
