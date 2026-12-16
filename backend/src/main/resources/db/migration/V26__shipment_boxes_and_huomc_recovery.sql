ALTER TABLE pack_order_item ADD COLUMN packed_box_id BIGINT NULL,
    ADD INDEX idx_order_item_packed_box (packed_box_id);

UPDATE pack_order_item i
JOIN (SELECT order_id, MIN(id) AS box_id FROM pack_order_box GROUP BY order_id HAVING COUNT(*) = 1) b
    ON b.order_id = i.order_id
SET i.packed_box_id = b.box_id
WHERE i.pack_status = 1;

ALTER TABLE pack_order_box
    ADD COLUMN sealed_weight DECIMAL(10,3) NULL,
    ADD COLUMN sealed_length_cm DECIMAL(10,2) NULL,
    ADD COLUMN sealed_width_cm DECIMAL(10,2) NULL,
    ADD COLUMN sealed_height_cm DECIMAL(10,2) NULL,
    ADD COLUMN carrier_track_no VARCHAR(100) NULL,
    ADD COLUMN carrier_label_url TEXT NULL,
    ADD COLUMN dispatched_at DATETIME NULL;

ALTER TABLE shipment
    ADD COLUMN provider_waybill_no VARCHAR(100) NULL,
    ADD COLUMN channel_waybill_no VARCHAR(100) NULL,
    ADD COLUMN huomc_waybill_no VARCHAR(100) NULL,
    MODIFY COLUMN label_url TEXT NULL;

-- Survives a failed local shipment transaction after an attempted provider call.
CREATE TABLE huomc_booking_attempt (
    order_id BIGINT NOT NULL PRIMARY KEY,
    customer_reference VARCHAR(50) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);
