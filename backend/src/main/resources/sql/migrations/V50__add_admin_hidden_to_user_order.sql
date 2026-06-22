ALTER TABLE user_order
    ADD COLUMN admin_hidden TINYINT NOT NULL DEFAULT 0 COMMENT '仅控制后台订单列表显示，不影响会员权益';

CREATE INDEX idx_user_order_admin_hidden ON user_order (admin_hidden, id);
