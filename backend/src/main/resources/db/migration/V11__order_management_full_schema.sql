-- V11: 订单管理模块字段与核心结构补齐（待拣货 -> 待报价 -> 待支付）

-- 1) pack_order 补齐订单管理关键字段（状态拆分、客服、仓库、结算、打印、金额）
ALTER TABLE pack_order
    ADD COLUMN cs_user_id BIGINT NULL COMMENT '客服ID' AFTER user_id,
    ADD COLUMN warehouse_code VARCHAR(32) NULL COMMENT '仓库代码' AFTER cs_user_id,
    ADD COLUMN payment_status TINYINT NOT NULL DEFAULT 0 COMMENT '支付状态：0待支付,1已支付,2补差中,3已完成' AFTER status,
    ADD COLUMN print_status TINYINT NOT NULL DEFAULT 0 COMMENT '打印状态：0未打印,1已打印' AFTER payment_status,
    ADD COLUMN settlement_method VARCHAR(32) NULL COMMENT '结算方式：PREPAID/COD/BALANCE' AFTER print_status,
    ADD COLUMN pricing_method VARCHAR(32) NULL COMMENT '计费方式：PACKAGE/ORDER' AFTER settlement_method,
    ADD COLUMN quote_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '报价金额' AFTER pricing_method,
    ADD COLUMN final_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '最终金额' AFTER quote_amount;

-- 2) 订单拣货任务表（独立于 order_packages 的任务状态）
CREATE TABLE IF NOT EXISTS order_pick_tasks (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_id BIGINT NOT NULL COMMENT '订单ID',
    parcel_id BIGINT NOT NULL COMMENT '包裹ID',
    tracking_no VARCHAR(100) NULL COMMENT '快递单号快照',
    goods_name VARCHAR(200) NULL COMMENT '物品名快照',
    shelf_no VARCHAR(100) NULL COMMENT '货位快照',
    item_weight DECIMAL(10,3) NULL COMMENT '物品重量快照',
    pick_status TINYINT NOT NULL DEFAULT 0 COMMENT '拣货状态：0未拣货,1已拣货',
    picked_at DATETIME NULL COMMENT '拣货完成时间',
    picked_by BIGINT NULL COMMENT '拣货操作人',
    images_json TEXT NULL COMMENT '拣货图片',
    camera_images_json TEXT NULL COMMENT '摄像头图片',
    remark VARCHAR(500) NULL COMMENT '拣货备注',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_parcel (order_id, parcel_id),
    KEY idx_order_id (order_id),
    KEY idx_pick_status (pick_status)
) COMMENT='订单拣货任务表';

-- 3) 订单日志表（流程日志）
CREATE TABLE IF NOT EXISTS order_logs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_id BIGINT NULL COMMENT '订单ID',
    order_no VARCHAR(100) NULL COMMENT '订单号',
    operation_type VARCHAR(64) NOT NULL COMMENT '操作类型',
    description VARCHAR(500) NULL COMMENT '描述',
    extra_json TEXT NULL COMMENT '扩展信息',
    operator_id BIGINT NULL COMMENT '操作人ID',
    operator_role VARCHAR(32) NULL COMMENT '操作人角色',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_order_no (order_no),
    KEY idx_operation_type (operation_type),
    KEY idx_created_at (created_at)
) COMMENT='订单操作日志';

-- 4) 包裹日志表（包裹流程日志）
CREATE TABLE IF NOT EXISTS package_logs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    parcel_id BIGINT NULL COMMENT '包裹ID',
    tracking_no VARCHAR(100) NULL COMMENT '快递单号',
    operation_type VARCHAR(64) NOT NULL COMMENT '操作类型',
    description VARCHAR(500) NULL COMMENT '描述',
    extra_json TEXT NULL COMMENT '扩展信息',
    operator_id BIGINT NULL COMMENT '操作人ID',
    operator_role VARCHAR(32) NULL COMMENT '操作人角色',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_tracking_no (tracking_no),
    KEY idx_operation_type (operation_type),
    KEY idx_created_at (created_at)
) COMMENT='包裹操作日志';

-- 5) 兼容业务命名：核心“表”结构（通过视图统一）
DROP VIEW IF EXISTS orders;
CREATE VIEW orders AS
SELECT
    id,
    order_no,
    user_id,
    cs_user_id,
    agent_id,
    channel_id,
    warehouse_code,
    receiver_name,
    receiver_phone,
    receiver_passport,
    receiver_post_code,
    receiver_country,
    receiver_address,
    status,
    payment_status,
    print_status,
    settlement_method,
    billing_method AS charge_method,
    pricing_method,
    package_count,
    box_count,
    billing_weight,
    quote_amount,
    payable_amount,
    paid_amount,
    balance_amount,
    final_amount,
    quote_remark,
    customer_remark,
    admin_remark,
    created_at,
    pick_time,
    pack_time,
    quote_time,
    pay_time,
    ship_time,
    receive_time,
    deleted
FROM pack_order;

DROP VIEW IF EXISTS order_packages;
CREATE VIEW order_packages AS
SELECT
    id,
    order_id,
    parcel_id,
    pick_status,
    picked_at,
    picked_by,
    pack_status,
    packed_at,
    item_weight,
    shelf_no_snapshot
FROM pack_order_item;

DROP VIEW IF EXISTS packages;
CREATE VIEW packages AS
SELECT
    id,
    user_id,
    agent_id,
    customer_code,
    tracking_no,
    system_no,
    goods_name,
    status,
    shelf_no,
    warehouse_code,
    receive_weight,
    length_cm,
    width_cm,
    height_cm,
    inbound_images,
    outbound_images,
    created_at,
    updated_at
FROM parcel;

DROP VIEW IF EXISTS order_boxes;
CREATE VIEW order_boxes AS
SELECT
    id,
    order_id,
    box_no,
    tracking_no,
    channel_id,
    actual_weight,
    weight,
    length_cm,
    width_cm,
    height_cm,
    volume_m3,
    volume_weight,
    billing_weight,
    density,
    route_name,
    service_option,
    custom_fee,
    route_fee,
    operation_fee,
    box_fee,
    total_amount,
    images_json,
    remark,
    created_at,
    updated_at
FROM pack_order_box;

DROP VIEW IF EXISTS order_fees;
CREATE VIEW order_fees AS
SELECT
    id,
    order_id,
    fee_type,
    fee_name,
    fee_name_en,
    amount,
    remark,
    created_at,
    updated_at
FROM pack_order_fee;
