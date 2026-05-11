-- V15: 发货图片字段
SET @sql = IF(
    EXISTS(
        SELECT 1
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = 'shipment'
          AND COLUMN_NAME = 'ship_images'
    ),
    'SELECT 1',
    'ALTER TABLE shipment ADD COLUMN ship_images TEXT NULL COMMENT ''发货图片JSON数组'' AFTER customs_doc_url'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
