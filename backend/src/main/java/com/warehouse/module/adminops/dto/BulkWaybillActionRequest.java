package com.warehouse.module.adminops.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class BulkWaybillActionRequest {
    @NotEmpty
    private List<Long> ids;

    @NotBlank
    private String action;

    private Map<String, Object> payload;
}
