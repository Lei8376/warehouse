-- V12: 包裹出库备注字段补齐（已入库/已出库修改场景）
SET @sql = IF(
    EXISTS(
        SELECT 1
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = 'parcel'
          AND COLUMN_NAME = 'outbound_remark'
    ),
    'SELECT 1',
    'ALTER TABLE parcel ADD COLUMN outbound_remark VARCHAR(500) NULL COMMENT ''出库备注'' AFTER outbound_images'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
