package com.warehouse.module.adminops.dto;

import lombok.Data;

import java.util.List;

@Data
public class OrderPickBatchStatusRequest {
    private List<Long> itemIds;
    /** 0=未拣货,1=已拣货 */
    private Integer pickStatus;
}
