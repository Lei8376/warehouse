package com.warehouse.module.adminops.dto;

import lombok.Data;

import java.util.List;

@Data
public class PickRequestDTO {
    /** 单个或批量包裹 ID */
    private List<Long> parcelIds;
    /** 出库图片 base64 列表（提交打包申请时可选） */
    private List<String> images;
    /** 出库备注 */
    private String remark;
}
