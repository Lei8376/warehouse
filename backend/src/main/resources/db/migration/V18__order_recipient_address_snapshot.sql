ALTER TABLE pack_order
    ADD COLUMN receiver_address_id BIGINT NULL COMMENT '提交订单时选中的地址簿记录',
    ADD COLUMN receiver_province VARCHAR(200) NULL COMMENT '收件省州快照',
    ADD COLUMN receiver_city VARCHAR(200) NULL COMMENT '收件城市快照',
    ADD COLUMN receiver_district VARCHAR(200) NULL COMMENT '收件区县快照';
