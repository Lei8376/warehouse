ALTER TABLE payment_record
    ADD COLUMN code_url VARCHAR(512) NULL COMMENT '微信原生支付二维码内容',
    ADD COLUMN expires_at DATETIME NULL COMMENT '微信下单支付有效期';
