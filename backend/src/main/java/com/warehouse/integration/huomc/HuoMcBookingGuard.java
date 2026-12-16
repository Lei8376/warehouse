package com.warehouse.integration.huomc;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class HuoMcBookingGuard {
    private final JdbcTemplate jdbc;

    public boolean hasAttempt(Long orderId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS(SELECT 1 FROM huomc_booking_attempt WHERE order_id = ?)", Boolean.class, orderId));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean claim(Long orderId, String reference) {
        return jdbc.update("""
                INSERT IGNORE INTO huomc_booking_attempt (order_id, customer_reference)
                VALUES (?, ?)
                """, orderId, reference) == 1;
    }
}
