package com.warehouse.module.adminops.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class PackageBatchDeleteRequest {
    @NotEmpty(message = "请选择要删除的包裹")
    private List<Long> ids;
    private String reason;
    private Boolean force;
    private Boolean pendingOnly;
    private Boolean stockOnly;
}
