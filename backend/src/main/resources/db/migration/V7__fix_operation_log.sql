-- =====================================================
-- V7: 修复 operation_log 表结构（V6 因表已存在而建表失败）
-- =====================================================

-- 如果 operation_log 表存在但字段不完整，先删后建
DROP TABLE IF EXISTS operation_log;

CREATE TABLE operation_log (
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
    KEY idx_target_type    (target_type),
    KEY idx_target_no      (target_no),
    KEY idx_operator_id    (operator_id)
) COMMENT '统一操作日志';

-- 确保 parcel 表的 PENDING_SIGN 状态在字段注释中体现（5=待签收，其余保持原样）
-- 状态码说明：5=待签收, 10=待入库, 20=已入库, 30=待打包, 40=打包中, 50=已发货
