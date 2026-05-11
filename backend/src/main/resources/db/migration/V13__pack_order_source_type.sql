-- V13: 订单来源类型（用户申请/后台申请/后台手工新增）
SET @sql = IF(
    EXISTS(
        SELECT 1
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = 'pack_order'
          AND COLUMN_NAME = 'source_type'
    ),
    'SELECT 1',
    'ALTER TABLE pack_order ADD COLUMN source_type VARCHAR(32) NOT NULL DEFAULT ''USER_APPLY'' COMMENT ''订单来源：USER_APPLY/ADMIN_APPLY/MANUAL_CREATE'' AFTER order_no'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
