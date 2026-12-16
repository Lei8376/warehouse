-- Existing channels keep their IDs, destination rules and order references.
ALTER TABLE logistics_channel
 ADD COLUMN warehouse_codes TEXT,
 ADD COLUMN restricted_flags VARCHAR(128) NOT NULL DEFAULT '',
 ADD COLUMN required_fields VARCHAR(128) NOT NULL DEFAULT '',
 ADD COLUMN transit_days VARCHAR(40),
 ADD COLUMN customer_visible TINYINT NOT NULL DEFAULT 1,
 ADD COLUMN archived TINYINT NOT NULL DEFAULT 0,
 ADD COLUMN min_weight_kg DECIMAL(10,3),
 ADD COLUMN longest_side_cm DECIMAL(10,2);
ALTER TABLE shipping_routes ADD COLUMN minimum_fee DECIMAL(10,2) DEFAULT 0;
INSERT INTO shipping_routes (route_name,default_cost_channel_id,enabled,volume_weight_factor,sort_order)
 SELECT c.name,c.id,c.status,c.volume_divisor,c.sort_order FROM logistics_channel c
 WHERE c.deleted=0 AND c.provider_type IN ('HUOMC','MANUAL') AND NOT EXISTS
 (SELECT 1 FROM shipping_routes r WHERE r.default_cost_channel_id=c.id AND r.deleted=0);
ALTER TABLE warehouse ADD COLUMN sender_name VARCHAR(100), ADD COLUMN sender_phone VARCHAR(30),
 ADD COLUMN sender_address VARCHAR(200), ADD COLUMN sender_post_code VARCHAR(20);
ALTER TABLE box_specs ADD COLUMN warehouse_code VARCHAR(32), ADD COLUMN tare_kg DECIMAL(10,3), ADD COLUMN cost DECIMAL(10,2);
ALTER TABLE pack_service_fees ADD COLUMN warehouse_code VARCHAR(32), ADD COLUMN category VARCHAR(20) DEFAULT 'SERVICE',
 ADD COLUMN unit VARCHAR(20), ADD COLUMN cost DECIMAL(10,2);
ALTER TABLE warehouse_workflow_settings ADD COLUMN pack_photo_required TINYINT NOT NULL DEFAULT 1;
CREATE TABLE carrier_products (
 product_code VARCHAR(30) PRIMARY KEY, product_name VARCHAR(255) NOT NULL, remark TEXT,
 available TINYINT NOT NULL, synced_at DATETIME NOT NULL
);
CREATE TABLE integration_events (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, action VARCHAR(60) NOT NULL, success TINYINT NOT NULL,
 summary VARCHAR(255) NOT NULL, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);
