package com.warehouse.module.dict.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "数据字典新增/编辑请求")
public class SysDictDTO {

    @NotBlank(message = "字典类型不能为空")
    @Schema(description = "字典类型，如 ABNORMAL_TYPE")
    private String dictType;

    @NotBlank(message = "字典代码不能为空")
    @Schema(description = "字典代码（同类型内唯一）")
    private String dictCode;

    @NotBlank(message = "中文名称不能为空")
    @Schema(description = "中文名称")
    private String dictName;

    @Schema(description = "英文名称")
    private String dictNameEn;

    @Schema(description = "排序号")
    private Integer sortOrder;

    @Schema(description = "备注")
    private String remark;
}
