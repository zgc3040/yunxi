ALTER TABLE user_order
    ADD COLUMN order_no VARCHAR(64) NULL COMMENT '订单号',
    ADD COLUMN pay_method VARCHAR(32) NULL COMMENT '支付方式',
    ADD COLUMN transaction_id VARCHAR(128) NULL COMMENT '第三方流水号',
    ADD COLUMN pay_time DATETIME(3) NULL COMMENT '支付时间';

CREATE INDEX idx_user_order_order_no ON user_order (order_no);