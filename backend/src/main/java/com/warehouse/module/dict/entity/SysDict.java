package com.warehouse.module.dict.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_dict")
@Schema(description = "系统数据字典")
public class SysDict {

    @TableId(type = IdType.AUTO)
    private Long id;

    @Schema(description = "字典类型：ABNORMAL_TYPE/TRACK_STATUS/FEE_TYPE/CARGO_UNIT")
    private String dictType;

    @Schema(description = "字典代码（同类型内唯一）")
    private String dictCode;

    @Schema(description = "中文名称")
    private String dictName;

    @Schema(description = "英文名称")
    private String dictNameEn;

    @Schema(description = "排序号")
    private Integer sortOrder;

    @Schema(description = "是否系统内置：1=是（不可删除）")
    private Integer isSystem;

    @Schema(description = "备注")
    private String remark;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
