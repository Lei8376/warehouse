-- V9: 修复包裹/订单真实流转断点

-- 1) 允许订单 channel_id 为空（用户提交打包时可不选渠道）
ALTER TABLE pack_order
    MODIFY COLUMN channel_id BIGINT NULL COMMENT '物流渠道ID（可为空，报价阶段再确定）';

-- 2) 入库尺寸与入库图片落库
ALTER TABLE parcel
    ADD COLUMN length_cm DECIMAL(10,2) NULL COMMENT '包裹长(cm)' AFTER receive_weight,
    ADD COLUMN width_cm DECIMAL(10,2) NULL COMMENT '包裹宽(cm)' AFTER length_cm,
    ADD COLUMN height_cm DECIMAL(10,2) NULL COMMENT '包裹高(cm)' AFTER width_cm,
    ADD COLUMN inbound_images TEXT NULL COMMENT '入库图片JSON数组(base64/url)' AFTER photo_urls;
