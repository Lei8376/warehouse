package com.warehouse.module.adminops.dto;

import lombok.Data;

import java.util.List;

@Data
public class OrderPickDeleteRequest {
    private List<Long> itemIds;
}
