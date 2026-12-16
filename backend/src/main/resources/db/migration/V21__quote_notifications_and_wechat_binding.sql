CREATE TABLE quote_notice (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    order_no VARCHAR(64) NOT NULL,
    amount DECIMAL(10,2) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    read_at DATETIME NULL,
    wechat_status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    UNIQUE KEY uk_quote_notice_order (order_id),
    KEY idx_quote_notice_user (user_id, read_at, id),
    KEY idx_quote_notice_wechat (wechat_status, id)
);

CREATE TABLE wechat_user_binding (
    user_id BIGINT NOT NULL PRIMARY KEY,
    open_id VARCHAR(100) CHARACTER SET ascii COLLATE ascii_bin NULL,
    oauth_state VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NULL,
    expires_at DATETIME NULL,
    UNIQUE KEY uk_wechat_user_openid (open_id)
);
