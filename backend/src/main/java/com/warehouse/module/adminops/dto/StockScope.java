package com.warehouse.module.adminops.dto;

import lombok.Data;

@Data
public class StockScope {
    private String zoneCode;
    private boolean noZone;
    private String position;
    private boolean issues;
    private Long selectedCustomer;
}
