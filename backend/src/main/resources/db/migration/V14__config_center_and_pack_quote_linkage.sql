-- V14: 配置中心（箱子/线路/服务费/保险）+ 打包报价联动字段

CREATE TABLE IF NOT EXISTS box_specs (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    box_name VARCHAR(100) NOT NULL,
    length DECIMAL(10,2) NOT NULL DEFAULT 0,
    width DECIMAL(10,2) NOT NULL DEFAULT 0,
    height DECIMAL(10,2) NOT NULL DEFAULT 0,
    price DECIMAL(10,2) NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0,
    KEY idx_box_specs_enabled (enabled, deleted)
);

CREATE TABLE IF NOT EXISTS shipping_routes (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    route_name VARCHAR(120) NOT NULL,
    region_id BIGINT NULL,
    express_id BIGINT NULL,
    default_cost_channel_id BIGINT NULL,
    weight_limit DECIMAL(10,2) NULL,
    is_group_route TINYINT NOT NULL DEFAULT 0,
    is_recommended TINYINT NOT NULL DEFAULT 0,
    sort_order INT NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    pricing_scope VARCHAR(20) NOT NULL DEFAULT 'PACKAGE',
    freight_calc_mode VARCHAR(20) NOT NULL DEFAULT 'MODE1',
    volume_weight_factor DECIMAL(10,2) NOT NULL DEFAULT 6000,
    billing_method VARCHAR(30) NOT NULL DEFAULT 'FIRST_WEIGHT',
    rounding_unit DECIMAL(10,2) NOT NULL DEFAULT 0.1,
    first_weight_price DECIMAL(10,2) NOT NULL DEFAULT 0,
    first_weight_gram INT NOT NULL DEFAULT 0,
    additional_gram INT NOT NULL DEFAULT 100,
    additional_price DECIMAL(10,2) NOT NULL DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0,
    KEY idx_shipping_routes_enabled (enabled, deleted),
    KEY idx_shipping_routes_sort (sort_order)
);

CREATE TABLE IF NOT EXISTS route_price_ranges (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    route_id BIGINT NOT NULL,
    start_weight DECIMAL(10,2) NOT NULL,
    end_weight DECIMAL(10,2) NOT NULL,
    type VARCHAR(30) NOT NULL DEFAULT 'RANGE',
    price DECIMAL(10,2) NOT NULL DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0,
    KEY idx_route_price_ranges_route (route_id, deleted)
);

CREATE TABLE IF NOT EXISTS pack_service_fees (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(120) NOT NULL,
    price DECIMAL(10,2) NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0,
    KEY idx_pack_service_fees_enabled (enabled, deleted)
);

CREATE TABLE IF NOT EXISTS insurance_configs (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(120) NOT NULL,
    insurance_type VARCHAR(20) NOT NULL DEFAULT 'PERCENT',
    percent DECIMAL(10,4) NULL,
    fixed_amount DECIMAL(10,2) NULL,
    max_amount DECIMAL(10,2) NULL,
    description VARCHAR(255) NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0,
    KEY idx_insurance_configs_enabled (enabled, deleted)
);

-- 打包箱子增加关联配置字段
SET @sql = IF(
    EXISTS(SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='pack_order_box' AND COLUMN_NAME='box_spec_id'),
    'SELECT 1',
    'ALTER TABLE pack_order_box ADD COLUMN box_spec_id BIGINT NULL AFTER tracking_no'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
    EXISTS(SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='pack_order_box' AND COLUMN_NAME='route_id'),
    'SELECT 1',
    'ALTER TABLE pack_order_box ADD COLUMN route_id BIGINT NULL AFTER box_spec_id'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
    EXISTS(SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='pack_order_box' AND COLUMN_NAME='service_fee_id'),
    'SELECT 1',
    'ALTER TABLE pack_order_box ADD COLUMN service_fee_id BIGINT NULL AFTER route_id'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
    EXISTS(SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='pack_order_box' AND COLUMN_NAME='insurance_config_id'),
    'SELECT 1',
    'ALTER TABLE pack_order_box ADD COLUMN insurance_config_id BIGINT NULL AFTER service_fee_id'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
    EXISTS(SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='pack_order_box' AND COLUMN_NAME='insurance_fee'),
    'SELECT 1',
    'ALTER TABLE pack_order_box ADD COLUMN insurance_fee DECIMAL(10,2) NULL AFTER box_fee'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
