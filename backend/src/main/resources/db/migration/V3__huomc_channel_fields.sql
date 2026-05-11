-- ========================================================
-- V3: 为 logistics_channel 表新增货满舱(维斯特诺)对接字段
-- ========================================================

ALTER TABLE logistics_channel
    ADD COLUMN huomc_product_code      VARCHAR(64)  NULL COMMENT '货满舱运输方式代码（productCode）' AFTER transfer_type,
    ADD COLUMN huomc_shipper_name      VARCHAR(64)  NULL COMMENT '货满舱发件人姓名（仓库名称）',
    ADD COLUMN huomc_shipper_phone     VARCHAR(32)  NULL COMMENT '货满舱发件人电话',
    ADD COLUMN huomc_shipper_company   VARCHAR(128) NULL COMMENT '货满舱发件人公司',
    ADD COLUMN huomc_shipper_province  VARCHAR(64)  NULL COMMENT '货满舱发件人省份',
    ADD COLUMN huomc_shipper_city      VARCHAR(64)  NULL COMMENT '货满舱发件人城市',
    ADD COLUMN huomc_shipper_post_code VARCHAR(16)  NULL COMMENT '货满舱发件人邮编',
    ADD COLUMN huomc_shipper_address   VARCHAR(256) NULL COMMENT '货满舱发件人详细地址';

ALTER TABLE logistics_channel
    MODIFY COLUMN provider_type VARCHAR(32) NULL
        COMMENT '渠道提供商类型：MANUAL=手工录入, CHINA_POST=中国邮政直连, HUOMC=货满舱(维斯特诺)平台';

INSERT INTO logistics_channel (
    name, code, volume_divisor, description, status, sort_order,
    provider_type,
    huomc_product_code,
    huomc_shipper_name, huomc_shipper_phone, huomc_shipper_company,
    huomc_shipper_province, huomc_shipper_city, huomc_shipper_post_code,
    huomc_shipper_address,
    deleted
) VALUES (
    '货满舱国际小包', 'HUOMC_INTL_001', 6000,
    '通过货满舱（维斯特诺）平台下单的国际小包渠道', 1, 10,
    'HUOMC',
    'YSFS007',
    '集运仓库', '13800000000', '集运平台（广州）有限公司',
    '广东', '广州', '510000',
    '广州市白云区仓库地址',
    0
) ON DUPLICATE KEY UPDATE name = name;
