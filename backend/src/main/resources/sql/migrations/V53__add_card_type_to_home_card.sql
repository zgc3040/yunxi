ALTER TABLE home_card ADD COLUMN card_type VARCHAR(20) NOT NULL DEFAULT 'feature' AFTER sort_order;

INSERT INTO home_card (sort_order, card_type, title, description, enabled) VALUES
(3, 'pricing', '陪伴额度', '当前版本按 token 额度扣减，绑定成功后可在网页实时查看剩余额度。', 1);