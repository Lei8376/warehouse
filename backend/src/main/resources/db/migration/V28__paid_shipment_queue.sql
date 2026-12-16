ALTER TABLE pack_order
    ADD COLUMN booking_pending TINYINT NOT NULL DEFAULT 0 COMMENT '已收款，等待自动获取货满舱面单',
    ADD INDEX idx_pack_order_booking (booking_pending, status, pay_status);
