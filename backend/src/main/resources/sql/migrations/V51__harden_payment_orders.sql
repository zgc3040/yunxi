ALTER TABLE user_order
    ADD COLUMN validity_days INT NOT NULL DEFAULT 0 COMMENT '下单时的套餐有效期快照，0 表示永久';

CREATE UNIQUE INDEX uk_user_order_order_no ON user_order (order_no);
CREATE UNIQUE INDEX uk_user_order_transaction_id ON user_order (transaction_id);
