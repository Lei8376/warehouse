-- =====================================================
-- V5: 新增功能模块（异常件、物流轨迹、对账账单、基础字典）
-- =====================================================

-- -------------------------------------------------------
-- 1. 异常件工单表
-- -------------------------------------------------------
CREATE TABLE abnormal_ticket (
    id               BIGINT       AUTO_INCREMENT PRIMARY KEY,
    ticket_no        VARCHAR(50)  NOT NULL UNIQUE         COMMENT '问题件单号 AB+yyyyMMddHHmmss+随机4位',
    parcel_id        BIGINT       NOT NULL                COMMENT '关联包裹ID',
    order_no         VARCHAR(100)                         COMMENT '关联集运订单号（可为空）',
    abnormal_type    VARCHAR(50)  NOT NULL                COMMENT '问题类型，参见字典 ABNORMAL_TYPE',
    description      TEXT                                 COMMENT '问题详细描述',
    status           TINYINT      NOT NULL DEFAULT 0      COMMENT '0=待处理,1=客户确认中,2=已处理,3=已退件,4=已销单',
    customer_action  VARCHAR(20)                          COMMENT 'RESEND=重新发送,ABANDON=放弃处理,RETURN=退回寄件人',
    resolution       TEXT                                 COMMENT '处理结果说明',
    handler_id       BIGINT                               COMMENT '处理操作员ID',
    resolved_at      DATETIME                             COMMENT '处理完成时间',
    created_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_parcel_id  (parcel_id),
    KEY idx_ticket_no  (ticket_no),
    KEY idx_status     (status)
) COMMENT '异常件工单表';

-- 在 parcel 表增加关联异常工单ID字段
ALTER TABLE parcel
    ADD COLUMN abnormal_ticket_id BIGINT NULL COMMENT '关联异常工单ID（若存在异常工单则填写）' AFTER abnormal_remark;

-- -------------------------------------------------------
-- 2. 物流轨迹表
-- -------------------------------------------------------
CREATE TABLE shipment_track (
    id               BIGINT       AUTO_INCREMENT PRIMARY KEY,
    order_id         BIGINT       NOT NULL                COMMENT '关联集运订单ID（pack_order.id）',
    order_no         VARCHAR(100)                         COMMENT '订单号（冗余，方便查询）',
    shipper_hawb_code VARCHAR(100)                        COMMENT '货满舱客户参考号',
    track_time       DATETIME                             COMMENT '轨迹时间',
    track_area       VARCHAR(200)                         COMMENT '当前地点',
    track_content    VARCHAR(500)                         COMMENT '轨迹描述',
    track_status     VARCHAR(50)                          COMMENT '轨迹状态名称',
    track_status_code VARCHAR(50)                         COMMENT '轨迹状态码',
    synced_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '同步时间',
    KEY idx_order_id (order_id),
    KEY idx_order_no (order_no)
) COMMENT '物流轨迹记录表（从货满舱同步）';

-- 在 shipment 表增加供应商单号关联字段
ALTER TABLE shipment
    ADD COLUMN shipper_hawb_code VARCHAR(100) NULL COMMENT '货满舱客户参考号（用于轨迹查询）' AFTER international_no,
    ADD COLUMN track_synced_at   DATETIME     NULL COMMENT '最后一次轨迹同步时间'             AFTER tracking_url;

-- -------------------------------------------------------
-- 3. 服务商对账账单主表
-- -------------------------------------------------------
CREATE TABLE provider_bill (
    id               BIGINT       AUTO_INCREMENT PRIMARY KEY,
    bill_no          VARCHAR(100)                         COMMENT '服务商账单号',
    provider_type    VARCHAR(32)  NOT NULL                COMMENT '服务商类型：HUOMC / CHINA_POST',
    bill_period      VARCHAR(20)  NOT NULL                COMMENT '账单周期，如 2026-04',
    total_amount     DECIMAL(12,2) NOT NULL DEFAULT 0     COMMENT '账单总金额（服务商应收）',
    currency_code    VARCHAR(10)  NOT NULL DEFAULT 'CNY'  COMMENT '币种',
    status           TINYINT      NOT NULL DEFAULT 0      COMMENT '0=待核对,1=核对中,2=已核对,3=有差异',
    diff_amount      DECIMAL(12,2) DEFAULT 0              COMMENT '总差异金额（正=服务商多收）',
    reconcile_time   DATETIME                             COMMENT '核对完成时间',
    reconcile_by     BIGINT                               COMMENT '核对操作员ID',
    file_url         VARCHAR(500)                         COMMENT '原始账单文件URL',
    remark           VARCHAR(500),
    created_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_period   (bill_period),
    KEY idx_status   (status)
) COMMENT '服务商对账账单主表';

-- -------------------------------------------------------
-- 4. 服务商账单明细表（每票运单）
-- -------------------------------------------------------
CREATE TABLE provider_bill_item (
    id               BIGINT       AUTO_INCREMENT PRIMARY KEY,
    bill_id          BIGINT       NOT NULL                COMMENT '关联账单ID',
    our_order_no     VARCHAR(100)                         COMMENT '我方订单号',
    provider_waybill VARCHAR(100)                         COMMENT '服务商运单号（serverHawbCode）',
    channel_waybill  VARCHAR(100)                         COMMENT '末端渠道运单号',
    charge_weight    DECIMAL(8,3)                         COMMENT '计费重量 KG',
    freight_amount   DECIMAL(10,2) DEFAULT 0              COMMENT '运费',
    fuel_surcharge   DECIMAL(10,2) DEFAULT 0              COMMENT '燃油附加费',
    remote_surcharge DECIMAL(10,2) DEFAULT 0              COMMENT '偏远附加费',
    other_fee        DECIMAL(10,2) DEFAULT 0              COMMENT '其他费用',
    total_amount     DECIMAL(10,2) DEFAULT 0              COMMENT '账单合计金额',
    system_amount    DECIMAL(10,2)                        COMMENT '我方系统预估金额',
    diff_amount      DECIMAL(10,2)                        COMMENT '差额（正=服务商多收）',
    diff_reason      VARCHAR(200)                         COMMENT '差异原因备注',
    status           TINYINT      NOT NULL DEFAULT 0      COMMENT '0=待核对,1=已核对,2=有差异',
    KEY idx_bill_id      (bill_id),
    KEY idx_order_no     (our_order_no),
    KEY idx_prov_waybill (provider_waybill)
) COMMENT '服务商账单明细表（按运单）';

-- -------------------------------------------------------
-- 5. 系统数据字典表
-- -------------------------------------------------------
CREATE TABLE sys_dict (
    id          BIGINT       AUTO_INCREMENT PRIMARY KEY,
    dict_type   VARCHAR(50)  NOT NULL  COMMENT '字典类型：ABNORMAL_TYPE/TRACK_STATUS/FEE_TYPE/CARGO_UNIT等',
    dict_code   VARCHAR(50)  NOT NULL  COMMENT '字典代码（唯一值）',
    dict_name   VARCHAR(100) NOT NULL  COMMENT '中文名称',
    dict_name_en VARCHAR(100)          COMMENT '英文名称',
    sort_order  INT          NOT NULL DEFAULT 0,
    is_system   TINYINT      NOT NULL DEFAULT 0 COMMENT '1=系统内置不可删除',
    remark      VARCHAR(200),
    deleted     TINYINT      NOT NULL DEFAULT 0,
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_type_code (dict_type, dict_code)
) COMMENT '系统数据字典';

-- 初始化字典数据：异常件类型
INSERT INTO sys_dict (dict_type, dict_code, dict_name, dict_name_en, sort_order, is_system) VALUES
('ABNORMAL_TYPE', 'WEIGHT_MISMATCH',  '重量与预报不符',   'Weight Mismatch',          1,  1),
('ABNORMAL_TYPE', 'PROHIBITED',       '违禁品/限运品',    'Prohibited Item',          2,  1),
('ABNORMAL_TYPE', 'DAMAGED',          '包裹破损',         'Damaged Package',          3,  1),
('ABNORMAL_TYPE', 'HOLD_BY_CUSTOMER', '客户要求暂扣',     'Hold by Customer Request', 4,  1),
('ABNORMAL_TYPE', 'ADDRESS_ERROR',    '地址有误',         'Address Error',            5,  1),
('ABNORMAL_TYPE', 'UNCLAIMED',        '无法认领/孤儿件',  'Unclaimed Package',        6,  1),
('ABNORMAL_TYPE', 'CUSTOMS_CLEARANCE','清关异常',         'Customs Issue',            7,  1),
('ABNORMAL_TYPE', 'OTHER',            '其他原因',         'Other',                    99, 1);

-- 初始化字典数据：物流轨迹状态
INSERT INTO sys_dict (dict_type, dict_code, dict_name, dict_name_en, sort_order, is_system) VALUES
('TRACK_STATUS', 'PENDING',           '待发运',       'Pending Shipment',       1,  1),
('TRACK_STATUS', 'PICKED_UP',         '已揽收',       'Picked Up',              2,  1),
('TRACK_STATUS', 'IN_TRANSIT',        '运输中',       'In Transit',             3,  1),
('TRACK_STATUS', 'CUSTOMS_CLEARANCE', '清关中',       'In Customs Clearance',   4,  1),
('TRACK_STATUS', 'CUSTOMS_CLEARED',   '清关完成',     'Customs Cleared',        5,  1),
('TRACK_STATUS', 'OUT_FOR_DELIVERY',  '派送中',       'Out for Delivery',       6,  1),
('TRACK_STATUS', 'DELIVERED',         '已签收',       'Delivered',              7,  1),
('TRACK_STATUS', 'EXCEPTION',         '轨迹异常',     'Exception',              8,  1),
('TRACK_STATUS', 'RETURNED',          '已退件',       'Returned',               9,  1);

-- 初始化字典数据：费用类型
INSERT INTO sys_dict (dict_type, dict_code, dict_name, dict_name_en, sort_order, is_system) VALUES
('FEE_TYPE', 'FREIGHT',       '运费',       'Freight',              1,  1),
('FEE_TYPE', 'FUEL',          '燃油附加费', 'Fuel Surcharge',       2,  1),
('FEE_TYPE', 'REMOTE',        '偏远附加费', 'Remote Surcharge',     3,  1),
('FEE_TYPE', 'CUSTOMS',       '报关费',     'Customs Fee',          4,  1),
('FEE_TYPE', 'TARIFF',        '关税',       'Tariff',               5,  1),
('FEE_TYPE', 'OVERSIZE',      '超规附加费', 'Oversize Fee',         6,  1),
('FEE_TYPE', 'OPERATION',     '操作费',     'Operation Fee',        7,  1),
('FEE_TYPE', 'VALUE_ADDED',   '增值服务费', 'Value-Added Fee',      8,  1);

-- 初始化字典数据：货物单位
INSERT INTO sys_dict (dict_type, dict_code, dict_name, dict_name_en, sort_order, is_system) VALUES
('CARGO_UNIT', 'PCS',  '件/个',  'Pieces',      1, 1),
('CARGO_UNIT', 'SET',  '套',     'Set',         2, 1),
('CARGO_UNIT', 'KG',   '千克',   'Kilogram',    3, 1),
('CARGO_UNIT', 'BOX',  '箱',     'Box',         4, 1),
('CARGO_UNIT', 'PAIR', '双/对',  'Pair',        5, 1);
