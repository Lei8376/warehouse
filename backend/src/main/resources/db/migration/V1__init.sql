-- =============================================
-- 集运平台数据库初始化脚本 V1
-- 数据库：warehouse_db
-- 字符集：utf8mb4
-- =============================================

CREATE DATABASE IF NOT EXISTS warehouse_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE warehouse_db;

-- -----------------------------------------------
-- 1. 系统用户表（统一三角色）
-- -----------------------------------------------
CREATE TABLE IF NOT EXISTS sys_user (
    id              BIGINT          NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    username        VARCHAR(50)     NOT NULL                COMMENT '用户名（唯一）',
    password        VARCHAR(100)    NOT NULL                COMMENT '密码（BCrypt加密）',
    real_name       VARCHAR(50)                             COMMENT '真实姓名',
    phone           VARCHAR(20)                             COMMENT '手机号',
    email           VARCHAR(100)                            COMMENT '邮箱',
    role            VARCHAR(20)     NOT NULL DEFAULT 'USER' COMMENT '角色：USER=用户, AGENT=货代, ADMIN=管理员',
    status          TINYINT         NOT NULL DEFAULT 1      COMMENT '状态：1=正常, 0=禁用',
    avatar          VARCHAR(500)                            COMMENT '头像URL',
    last_login_time DATETIME                                COMMENT '最后登录时间',
    last_login_ip   VARCHAR(50)                             COMMENT '最后登录IP',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted         TINYINT         NOT NULL DEFAULT 0      COMMENT '逻辑删除：0=正常, 1=已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username),
    KEY idx_phone (phone),
    KEY idx_role (role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统用户表';

-- -----------------------------------------------
-- 2. 货代机构表
-- -----------------------------------------------
CREATE TABLE IF NOT EXISTS agent (
    id              BIGINT          NOT NULL AUTO_INCREMENT COMMENT '货代ID',
    user_id         BIGINT          NOT NULL                COMMENT '关联sys_user.id（货代账号）',
    company_name    VARCHAR(100)    NOT NULL                COMMENT '公司/店铺名称',
    contact_name    VARCHAR(50)                             COMMENT '联系人姓名',
    contact_phone   VARCHAR(20)                             COMMENT '联系电话',
    invite_code     VARCHAR(32)     NOT NULL                COMMENT '专属邀请码（唯一）',
    settlement_rate DECIMAL(5,4)    NOT NULL DEFAULT 1.0000 COMMENT '结算费率（1.0=100%，平台抽佣用）',
    deposit         DECIMAL(12,2)   NOT NULL DEFAULT 0.00   COMMENT '保证金余额',
    status          TINYINT         NOT NULL DEFAULT 1      COMMENT '状态：1=正常, 0=停用',
    remark          VARCHAR(500)                            COMMENT '备注',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted         TINYINT         NOT NULL DEFAULT 0      COMMENT '逻辑删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_id (user_id),
    UNIQUE KEY uk_invite_code (invite_code),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='货代机构表';

-- -----------------------------------------------
-- 3. 用户-货代绑定关系表（不可篡改）
-- -----------------------------------------------
CREATE TABLE IF NOT EXISTS user_agent_bind (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '绑定ID',
    user_id     BIGINT      NOT NULL                COMMENT '用户ID',
    agent_id    BIGINT      NOT NULL                COMMENT '货代ID',
    bind_time   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '绑定时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_id (user_id)                 COMMENT '一个用户只能绑定一个货代',
    KEY idx_agent_id (agent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户-货代绑定关系表（不可修改）';

-- -----------------------------------------------
-- 4. 物流渠道表
-- -----------------------------------------------
CREATE TABLE IF NOT EXISTS logistics_channel (
    id              BIGINT          NOT NULL AUTO_INCREMENT COMMENT '渠道ID',
    name            VARCHAR(100)    NOT NULL                COMMENT '渠道名称',
    code            VARCHAR(50)     NOT NULL                COMMENT '渠道代码（唯一）',
    volume_divisor  INT             NOT NULL DEFAULT 6000   COMMENT '材积除数（cm³/kg）',
    description     VARCHAR(500)                            COMMENT '渠道说明',
    status          TINYINT         NOT NULL DEFAULT 1      COMMENT '状态：1=启用, 0=停用',
    sort_order      INT             NOT NULL DEFAULT 0      COMMENT '排序权重',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted         TINYINT         NOT NULL DEFAULT 0      COMMENT '逻辑删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_code (code),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='物流渠道表';

-- -----------------------------------------------
-- 5. 渠道阶梯底价表
-- -----------------------------------------------
CREATE TABLE IF NOT EXISTS channel_price_rule (
    id              BIGINT          NOT NULL AUTO_INCREMENT COMMENT 'ID',
    channel_id      BIGINT          NOT NULL                COMMENT '渠道ID',
    min_weight      DECIMAL(8,3)    NOT NULL DEFAULT 0      COMMENT '重量区间起（kg，含）',
    max_weight      DECIMAL(8,3)                            COMMENT '重量区间止（kg，不含，NULL表示无上限）',
    first_weight    DECIMAL(8,3)    NOT NULL                COMMENT '首重计费（kg）',
    first_price     DECIMAL(10,2)   NOT NULL                COMMENT '首重价格（元）',
    additional_weight DECIMAL(8,3)  NOT NULL DEFAULT 0.5    COMMENT '续重单位（kg）',
    additional_price  DECIMAL(10,2) NOT NULL                COMMENT '续重单价（元/续重单位）',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_channel_id (channel_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='渠道阶梯底价规则表';

-- -----------------------------------------------
-- 6. 货代二级加价规则表
-- -----------------------------------------------
CREATE TABLE IF NOT EXISTS agent_price_rule (
    id              BIGINT          NOT NULL AUTO_INCREMENT COMMENT 'ID',
    agent_id        BIGINT          NOT NULL                COMMENT '货代ID',
    channel_id      BIGINT          NOT NULL                COMMENT '渠道ID',
    markup_type     VARCHAR(20)     NOT NULL DEFAULT 'FIXED' COMMENT '加价类型：FIXED=固定金额, PERCENT=百分比',
    markup_value    DECIMAL(10,4)   NOT NULL DEFAULT 0      COMMENT '加价值（FIXED时单位为元，PERCENT时如0.15表示加价15%）',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_agent_channel (agent_id, channel_id),
    KEY idx_agent_id (agent_id),
    KEY idx_channel_id (channel_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='货代二级加价规则表';

-- -----------------------------------------------
-- 7. 包裹主表
-- -----------------------------------------------
CREATE TABLE IF NOT EXISTS parcel (
    id              BIGINT          NOT NULL AUTO_INCREMENT COMMENT '包裹ID',
    user_id         BIGINT          NOT NULL                COMMENT '归属用户ID',
    agent_id        BIGINT          NOT NULL                COMMENT '货代ID（强关联，不可篡改）',
    tracking_no     VARCHAR(64)     NOT NULL                COMMENT '国内快递单号（唯一）',
    carrier         VARCHAR(50)                             COMMENT '国内快递公司',
    goods_name      VARCHAR(255)                            COMMENT '物品名称',
    declared_value  DECIMAL(10,2)   NOT NULL DEFAULT 0.00   COMMENT '申报价值（元）',
    quantity        INT             NOT NULL DEFAULT 1      COMMENT '件数',
    shelf_no        VARCHAR(32)                             COMMENT '货架位编号',
    status          TINYINT         NOT NULL DEFAULT 10     COMMENT '状态：10=待入库, 20=已入库, 30=待打包, 40=打包中, 50=已发货',
    in_time         DATETIME                                COMMENT '入库时间',
    in_operator     BIGINT                                  COMMENT '入库操作员（sys_user.id）',
    is_abnormal     TINYINT         NOT NULL DEFAULT 0      COMMENT '是否异常件：0=正常, 1=异常',
    abnormal_type   VARCHAR(50)                             COMMENT '异常类型：PROHIBITED=违禁品, UNCLAIMED=无主包裹, OTHER=其他',
    abnormal_remark VARCHAR(500)                            COMMENT '异常备注',
    photo_urls      TEXT                                    COMMENT '包裹照片URL列表（JSON数组）',
    weight_video    VARCHAR(500)                            COMMENT '称重视频URL',
    remark          VARCHAR(500)                            COMMENT '用户备注',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted         TINYINT         NOT NULL DEFAULT 0      COMMENT '逻辑删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_tracking_no (tracking_no),
    KEY idx_user_id (user_id),
    KEY idx_agent_id (agent_id),
    KEY idx_status (status),
    KEY idx_in_time (in_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='包裹主表';

-- -----------------------------------------------
-- 8. 打包订单表
-- -----------------------------------------------
CREATE TABLE IF NOT EXISTS pack_order (
    id                  BIGINT          NOT NULL AUTO_INCREMENT COMMENT '订单ID',
    order_no            VARCHAR(32)     NOT NULL                COMMENT '订单号（唯一）',
    user_id             BIGINT          NOT NULL                COMMENT '用户ID',
    agent_id            BIGINT          NOT NULL                COMMENT '货代ID',
    channel_id          BIGINT          NOT NULL                COMMENT '物流渠道ID',
    -- 增值服务
    svc_remove_package  TINYINT         NOT NULL DEFAULT 0      COMMENT '去外包装：0=否, 1=是',
    svc_reinforce       TINYINT         NOT NULL DEFAULT 0      COMMENT '加固：0=否, 1=是',
    svc_photo           TINYINT         NOT NULL DEFAULT 0      COMMENT '拍照：0=否, 1=是',
    -- 称重计费快照（操作员录入，系统快照时写入，不可再修改）
    actual_weight       DECIMAL(8,3)                            COMMENT '实际重量（kg）',
    volume_weight       DECIMAL(8,3)                            COMMENT '材积重量（kg）',
    billing_weight      DECIMAL(8,3)                            COMMENT '计费重量（取实重与材积重的较大值）',
    length_cm           DECIMAL(8,2)                            COMMENT '长（cm）',
    width_cm            DECIMAL(8,2)                            COMMENT '宽（cm）',
    height_cm           DECIMAL(8,2)                            COMMENT '高（cm）',
    -- 费用快照
    base_freight        DECIMAL(10,2)                           COMMENT '平台底价运费（快照）',
    agent_markup        DECIMAL(10,2)   NOT NULL DEFAULT 0.00   COMMENT '货代加价金额（快照）',
    total_freight       DECIMAL(10,2)                           COMMENT '用户实付运费',
    value_added_fee     DECIMAL(10,2)   NOT NULL DEFAULT 0.00   COMMENT '增值服务费',
    total_amount        DECIMAL(10,2)                           COMMENT '订单总金额',
    -- 状态与支付
    status              TINYINT         NOT NULL DEFAULT 10     COMMENT '状态：10=待支付, 20=已支付, 30=打包中, 40=已发货, 50=取消',
    pay_status          TINYINT         NOT NULL DEFAULT 0      COMMENT '支付状态：0=未支付, 1=已支付, 2=已退款',
    pay_time            DATETIME                                COMMENT '支付时间',
    pay_transaction_id  VARCHAR(100)                            COMMENT '支付流水号（微信支付返回）',
    pack_time           DATETIME                                COMMENT '打包完成时间',
    pack_operator       BIGINT                                  COMMENT '打包操作员',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted             TINYINT         NOT NULL DEFAULT 0      COMMENT '逻辑删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_user_id (user_id),
    KEY idx_agent_id (agent_id),
    KEY idx_status (status),
    KEY idx_pay_status (pay_status),
    KEY idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='打包订单表';

-- -----------------------------------------------
-- 9. 订单-包裹明细表
-- -----------------------------------------------
CREATE TABLE IF NOT EXISTS pack_order_item (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT 'ID',
    order_id    BIGINT      NOT NULL                COMMENT '订单ID',
    parcel_id   BIGINT      NOT NULL                COMMENT '包裹ID',
    PRIMARY KEY (id),
    KEY idx_order_id (order_id),
    KEY idx_parcel_id (parcel_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单包裹明细表';

-- -----------------------------------------------
-- 10. 发货/出库记录表
-- -----------------------------------------------
CREATE TABLE IF NOT EXISTS shipment (
    id                  BIGINT          NOT NULL AUTO_INCREMENT COMMENT '发货记录ID',
    order_id            BIGINT          NOT NULL                COMMENT '订单ID',
    international_no    VARCHAR(100)                            COMMENT '国际干线运单号',
    carrier             VARCHAR(100)                            COMMENT '承运商',
    ship_time           DATETIME                                COMMENT '发货时间',
    estimated_arrival   DATE                                    COMMENT '预计到达日期',
    tracking_url        VARCHAR(500)                            COMMENT '物流轨迹查询URL',
    label_url           VARCHAR(500)                            COMMENT '面单文件URL',
    customs_doc_url     VARCHAR(500)                            COMMENT '报关文件URL',
    status              TINYINT         NOT NULL DEFAULT 1      COMMENT '状态：1=已发货, 2=运输中, 3=已到达, 4=异常',
    operator_id         BIGINT                                  COMMENT '操作员ID',
    remark              VARCHAR(500)                            COMMENT '备注',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_id (order_id),
    KEY idx_international_no (international_no),
    KEY idx_ship_time (ship_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='发货出库记录表';

-- -----------------------------------------------
-- 11. 支付流水表
-- -----------------------------------------------
CREATE TABLE IF NOT EXISTS payment_record (
    id                  BIGINT          NOT NULL AUTO_INCREMENT COMMENT '支付记录ID',
    order_id            BIGINT          NOT NULL                COMMENT '关联订单ID',
    user_id             BIGINT          NOT NULL                COMMENT '用户ID',
    pay_channel         VARCHAR(20)     NOT NULL DEFAULT 'WECHAT' COMMENT '支付渠道：WECHAT=微信支付',
    -- 防重校验（防止微信回调重试导致双重扣款）
    out_trade_no        VARCHAR(64)     NOT NULL                COMMENT '商户订单号（唯一，用于防重）',
    transaction_id      VARCHAR(100)                            COMMENT '第三方支付流水号',
    amount              DECIMAL(10,2)   NOT NULL                COMMENT '支付金额（元）',
    status              TINYINT         NOT NULL DEFAULT 0      COMMENT '状态：0=待支付, 1=支付成功, 2=支付失败, 3=已退款',
    pay_time            DATETIME                                COMMENT '支付成功时间',
    notify_time         DATETIME                                COMMENT '异步通知到达时间',
    -- 预留微信支付字段
    prepay_id           VARCHAR(100)                            COMMENT '微信预支付ID（JSAPI使用）',
    openid              VARCHAR(100)                            COMMENT '用户微信OpenID',
    refund_no           VARCHAR(64)                             COMMENT '退款单号',
    refund_amount       DECIMAL(10,2)                           COMMENT '退款金额',
    refund_time         DATETIME                                COMMENT '退款时间',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_out_trade_no (out_trade_no)         COMMENT '防重复支付核心约束',
    KEY idx_order_id (order_id),
    KEY idx_user_id (user_id),
    KEY idx_transaction_id (transaction_id),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='支付流水表';

-- -----------------------------------------------
-- 12. 财务分账账本表
-- -----------------------------------------------
CREATE TABLE IF NOT EXISTS finance_ledger (
    id              BIGINT          NOT NULL AUTO_INCREMENT COMMENT 'ID',
    order_id        BIGINT          NOT NULL                COMMENT '订单ID',
    user_id         BIGINT          NOT NULL                COMMENT '用户ID',
    agent_id        BIGINT          NOT NULL                COMMENT '货代ID',
    total_amount    DECIMAL(10,2)   NOT NULL                COMMENT '订单总金额',
    base_freight    DECIMAL(10,2)   NOT NULL                COMMENT '平台底价（平台收入部分）',
    agent_profit    DECIMAL(10,2)   NOT NULL DEFAULT 0.00   COMMENT '货代利润（加价金额）',
    value_added_fee DECIMAL(10,2)   NOT NULL DEFAULT 0.00   COMMENT '增值服务费（归平台）',
    settle_status   TINYINT         NOT NULL DEFAULT 0      COMMENT '结算状态：0=待结算, 1=已结算',
    settle_time     DATETIME                                COMMENT '结算时间',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_id (order_id),
    KEY idx_agent_id (agent_id),
    KEY idx_settle_status (settle_status),
    KEY idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='财务分账账本表';

-- -----------------------------------------------
-- 13. 提现申请表
-- -----------------------------------------------
CREATE TABLE IF NOT EXISTS withdraw_apply (
    id              BIGINT          NOT NULL AUTO_INCREMENT COMMENT '提现申请ID',
    agent_id        BIGINT          NOT NULL                COMMENT '货代ID',
    amount          DECIMAL(12,2)   NOT NULL                COMMENT '申请提现金额',
    bank_name       VARCHAR(100)                            COMMENT '收款银行',
    bank_account    VARCHAR(50)                             COMMENT '收款账号',
    bank_holder     VARCHAR(50)                             COMMENT '户名',
    status          TINYINT         NOT NULL DEFAULT 0      COMMENT '状态：0=待审批, 1=已通过, 2=已拒绝, 3=已打款',
    apply_remark    VARCHAR(500)                            COMMENT '申请备注',
    review_remark   VARCHAR(500)                            COMMENT '审批备注',
    reviewer_id     BIGINT                                  COMMENT '审批人ID',
    review_time     DATETIME                                COMMENT '审批时间',
    remit_time      DATETIME                                COMMENT '打款时间',
    remit_proof     VARCHAR(500)                            COMMENT '打款凭证URL',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_agent_id (agent_id),
    KEY idx_status (status),
    KEY idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='提现申请表';

-- -----------------------------------------------
-- 14. 操作日志表（审计追踪）
-- -----------------------------------------------
CREATE TABLE IF NOT EXISTS operation_log (
    id          BIGINT          NOT NULL AUTO_INCREMENT COMMENT 'ID',
    user_id     BIGINT                                  COMMENT '操作用户ID',
    username    VARCHAR(50)                             COMMENT '操作用户名',
    module      VARCHAR(50)                             COMMENT '模块（PARCEL/ORDER/WMS等）',
    action      VARCHAR(100)                            COMMENT '操作描述',
    target_id   BIGINT                                  COMMENT '操作对象ID',
    detail      TEXT                                    COMMENT '操作详情（JSON）',
    ip          VARCHAR(50)                             COMMENT '操作IP',
    created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (id),
    KEY idx_user_id (user_id),
    KEY idx_module (module),
    KEY idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='操作日志表';

-- =============================================
-- 初始化管理员账号（密码：Admin@123，BCrypt加密）
-- =============================================
INSERT INTO sys_user (username, password, real_name, role, status)
VALUES ('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iMB6gqLQpOJFQMm5C5RxpPfWvWFG', '超级管理员', 'ADMIN', 1);
