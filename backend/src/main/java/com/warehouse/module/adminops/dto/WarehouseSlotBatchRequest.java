package com.warehouse.module.adminops.dto;

import lombok.Data;

import java.util.List;

@Data
public class WarehouseSlotBatchRequest {

    /** 要操作的库位 ID 列表 */
    private List<Long> ids;

    /** 批量修改的目标状态（1=启用/空闲 0=停用 2=占用），null=不修改 */
    private Integer status;

    /** 批量修改仓库归属 */
    private String warehouseCode;

    /** 批量删除标志 */
    private Boolean delete;
}
