-- =====================================================
-- V6: 管理员一期（订单操作 + 集运操作）后端能力补齐
-- =====================================================

-- -----------------------------------------------------
-- 1. 用户客户代码
-- -----------------------------------------------------
ALTER TABLE sys_user
    ADD COLUMN customer_code VARCHAR(32) NULL COMMENT '客户代码（管理员台账与仓库分配使用）' AFTER username;

UPDATE sys_user
SET customer_code = CONCAT('CUST', LPAD(id, 6, '0'))
WHERE customer_code IS NULL OR customer_code = '';

-- -----------------------------------------------------
-- 2. 包裹/运单台账增强字段
-- -----------------------------------------------------
ALTER TABLE parcel
    ADD COLUMN system_no VARCHAR(50) NULL COMMENT '系统单号（全局唯一）' AFTER tracking_no,
    ADD COLUMN customer_code VARCHAR(32) NULL COMMENT '客户代码（冗余）' AFTER agent_id,
    ADD COLUMN warehouse_code VARCHAR(32) NULL COMMENT '仓库代码' AFTER shelf_no,
    ADD COLUMN customer_level VARCHAR(32) NULL COMMENT '客户等级' AFTER customer_code,
    ADD COLUMN transport_mode VARCHAR(64) NULL COMMENT '运输方式' AFTER status,
    ADD COLUMN service_channel VARCHAR(64) NULL COMMENT '服务渠道' AFTER transport_mode,
    ADD COLUMN receiving_org VARCHAR(64) NULL COMMENT '收货机构' AFTER service_channel,
    ADD COLUMN internal_remark VARCHAR(255) NULL COMMENT '内部备注' AFTER remark,
    ADD COLUMN forecast_weight DECIMAL(8,3) NULL COMMENT '预报实重（kg）' AFTER declared_value,
    ADD COLUMN receive_weight DECIMAL(8,3) NULL COMMENT '收货实重（kg）' AFTER forecast_weight,
    ADD COLUMN ship_weight DECIMAL(8,3) NULL COMMENT '出货实重（kg）' AFTER receive_weight,
    ADD COLUMN chargeable_weight DECIMAL(8,3) NULL COMMENT '计费重量（kg）' AFTER ship_weight,
    ADD COLUMN receive_volume DECIMAL(10,3) NULL COMMENT '收货立方' AFTER chargeable_weight,
    ADD COLUMN ship_volume DECIMAL(10,3) NULL COMMENT '出货立方' AFTER receive_volume,
    ADD COLUMN provider_waybill_no VARCHAR(100) NULL COMMENT '服务商单号' AFTER service_channel,
    ADD COLUMN channel_waybill_no VARCHAR(100) NULL COMMENT '渠道转单号' AFTER provider_waybill_no,
    ADD COLUMN master_waybill_no VARCHAR(100) NULL COMMENT '主单号' AFTER channel_waybill_no,
    ADD COLUMN fba_no VARCHAR(100) NULL COMMENT 'FBA单号' AFTER master_waybill_no,
    ADD COLUMN vat_no VARCHAR(100) NULL COMMENT 'VAT号' AFTER fba_no,
    ADD COLUMN container_no VARCHAR(100) NULL COMMENT '集装箱/柜号' AFTER vat_no,
    ADD COLUMN extra_service VARCHAR(255) NULL COMMENT '额外服务' AFTER container_no,
    ADD COLUMN receivable_amount DECIMAL(10,2) NULL COMMENT '应收金额' AFTER extra_service,
    ADD COLUMN payable_amount DECIMAL(10,2) NULL COMMENT '应付金额' AFTER receivable_amount,
    ADD COLUMN profit_amount DECIMAL(10,2) NULL COMMENT '利润' AFTER payable_amount,
    ADD COLUMN label_printed TINYINT NOT NULL DEFAULT 0 COMMENT '标签打印状态' AFTER profit_amount,
    ADD COLUMN return_type VARCHAR(50) NULL COMMENT '退件类型' AFTER label_printed,
    ADD COLUMN sign_time DATETIME NULL COMMENT '签收时间' AFTER updated_at;

UPDATE parcel
SET system_no = CONCAT('SYS', LPAD(id, 8, '0'))
WHERE system_no IS NULL OR system_no = '';

CREATE UNIQUE INDEX uk_parcel_system_no ON parcel (system_no);
CREATE INDEX idx_parcel_customer_code ON parcel (customer_code);
CREATE INDEX idx_parcel_warehouse_code ON parcel (warehouse_code);

-- -----------------------------------------------------
-- 3. 仓库配置表
-- -----------------------------------------------------
CREATE TABLE warehouse_config (
    id                BIGINT       AUTO_INCREMENT PRIMARY KEY,
    warehouse_code    VARCHAR(32)  NOT NULL COMMENT '仓库代码',
    zone_code         VARCHAR(32)  NOT NULL COMMENT '排号/区域，如 A1',
    layer_no          INT          NOT NULL COMMENT '层号',
    slot_no           INT          NOT NULL COMMENT '位号',
    full_slot_code    VARCHAR(64)  NOT NULL COMMENT '完整库位编码，如 A1-3-5',
    pack_fee          DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '打包费用',
    material_fee      DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '物料费用',
    inspection_fee    DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '验货费用',
    status            TINYINT      NOT NULL DEFAULT 1 COMMENT '1=启用,0=停用',
    remark            VARCHAR(255) NULL,
    created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_full_slot_code (full_slot_code),
    KEY idx_warehouse_code (warehouse_code)
) COMMENT '仓库库位与费用配置';

INSERT INTO warehouse_config (warehouse_code, zone_code, layer_no, slot_no, full_slot_code, pack_fee, material_fee, inspection_fee, remark)
VALUES
('WH-A1', 'A1', 1, 1, 'WH-A1-1-1', 0, 0, 0, '默认仓位'),
('WH-A1', 'A1', 1, 2, 'WH-A1-1-2', 0, 0, 0, '默认仓位'),
('WH-A1', 'A1', 2, 1, 'WH-A1-2-1', 0, 0, 0, '默认仓位');

-- -----------------------------------------------------
-- 4. 操作日志表
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS operation_log (
    id                BIGINT       AUTO_INCREMENT PRIMARY KEY,
    operation_type    VARCHAR(64)  NOT NULL COMMENT '操作类型',
    target_type       VARCHAR(64)  NOT NULL COMMENT '目标类型',
    target_id         VARCHAR(64)  NULL COMMENT '目标ID',
    target_no         VARCHAR(100) NULL COMMENT '目标编号',
    description       VARCHAR(500) NULL COMMENT '操作说明',
    extra_json        TEXT         NULL COMMENT '扩展信息 JSON',
    operator_id       BIGINT       NULL COMMENT '操作人ID',
    operator_role     VARCHAR(32)  NULL COMMENT '操作人角色',
    created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_operation_type (operation_type),
    KEY idx_target_type (target_type),
    KEY idx_target_no (target_no),
    KEY idx_operator_id (operator_id)
) COMMENT '统一操作日志';
