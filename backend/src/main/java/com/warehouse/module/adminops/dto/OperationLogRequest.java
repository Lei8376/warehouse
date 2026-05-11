package com.warehouse.module.adminops.dto;

import lombok.Data;

import java.util.Map;

@Data
public class OperationLogRequest {
    private String operationType;
    private String targetType;
    private String targetId;
    private String targetNo;
    private String description;
    private Map<String, Object> extra;
}
