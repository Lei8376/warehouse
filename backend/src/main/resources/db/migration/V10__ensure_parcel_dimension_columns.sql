-- V10: 兜底修复 parcel 列结构漂移，避免 admin/ops/waybills 查询 500
-- 兼容 MySQL 5.7/8.0：不使用 ADD COLUMN IF NOT EXISTS

-- 1) 包裹尺寸与入库图片字段（幂等）
SET @sql = (
    SELECT IF(
        EXISTS(
            SELECT 1
            FROM information_schema.columns
            WHERE table_schema = DATABASE()
              AND table_name = 'parcel'
              AND column_name = 'length_cm'
        ),
        'SELECT 1',
        'ALTER TABLE parcel ADD COLUMN length_cm DECIMAL(10,2) NULL COMMENT ''包裹长(cm)'' AFTER receive_weight'
    )
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (
    SELECT IF(
        EXISTS(
            SELECT 1
            FROM information_schema.columns
            WHERE table_schema = DATABASE()
              AND table_name = 'parcel'
              AND column_name = 'width_cm'
        ),
        'SELECT 1',
        'ALTER TABLE parcel ADD COLUMN width_cm DECIMAL(10,2) NULL COMMENT ''包裹宽(cm)'' AFTER length_cm'
    )
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (
    SELECT IF(
        EXISTS(
            SELECT 1
            FROM information_schema.columns
            WHERE table_schema = DATABASE()
              AND table_name = 'parcel'
              AND column_name = 'height_cm'
        ),
        'SELECT 1',
        'ALTER TABLE parcel ADD COLUMN height_cm DECIMAL(10,2) NULL COMMENT ''包裹高(cm)'' AFTER width_cm'
    )
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (
    SELECT IF(
        EXISTS(
            SELECT 1
            FROM information_schema.columns
            WHERE table_schema = DATABASE()
              AND table_name = 'parcel'
              AND column_name = 'inbound_images'
        ),
        'SELECT 1',
        'ALTER TABLE parcel ADD COLUMN inbound_images TEXT NULL COMMENT ''入库图片JSON数组(base64/url)'' AFTER photo_urls'
    )
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2) 订单渠道允许为空（幂等）
ALTER TABLE pack_order
    MODIFY COLUMN channel_id BIGINT NULL COMMENT '物流渠道ID（可为空，报价阶段再确定）';
