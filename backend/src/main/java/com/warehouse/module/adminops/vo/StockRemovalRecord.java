package com.warehouse.module.adminops.vo;

import java.time.LocalDateTime;

public record StockRemovalRecord(Long id, String trackingNo, String customerName,
                                 String reason, LocalDateTime removedAt) {
}
