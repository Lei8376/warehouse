-- 手工补丁（当未启用 Flyway 或需紧急热修时执行）
-- 目标：修复登录后管理员首页 /api/admin/ops/waybills 500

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

ALTER TABLE pack_order
    MODIFY COLUMN channel_id BIGINT NULL COMMENT '物流渠道ID（可为空，报价阶段再确定）';
