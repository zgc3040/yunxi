CREATE TABLE IF NOT EXISTS membership_plan (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    plan_type VARCHAR(32) NOT NULL DEFAULT 'MEMBER',
    plan_name VARCHAR(100) NOT NULL,
    description VARCHAR(500) NULL,
    price DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    original_price DECIMAL(10, 2) NULL,
    validity_days INT NOT NULL DEFAULT 30,
    quota_tokens BIGINT NOT NULL DEFAULT 0,
    left_label VARCHAR(60) NULL,
    right_label VARCHAR(60) NULL,
    sort_order INT NOT NULL DEFAULT 0,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    is_deleted TINYINT(1) NOT NULL DEFAULT 0,
    INDEX idx_membership_plan_type_sort (plan_type, sort_order, id),
    INDEX idx_membership_plan_enabled (enabled, is_deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO membership_plan(plan_type, plan_name, description, price, original_price, validity_days, quota_tokens,
    left_label, right_label, sort_order, enabled)
SELECT 'MEMBER', '一天体验会员', '适合轻度体验 AI 陪伴', 1.00, 9.90, 1, 50000, '体验', '限时优惠', 1, 1
WHERE NOT EXISTS (SELECT 1 FROM membership_plan WHERE plan_name = '一天体验会员' AND is_deleted = 0);

INSERT INTO membership_plan(plan_type, plan_name, description, price, original_price, validity_days, quota_tokens,
    left_label, right_label, sort_order, enabled)
SELECT 'MEMBER', '月度会员', '适合日常陪伴与角色互动', 29.90, 59.90, 30, 1500000, '推荐', '', 2, 1
WHERE NOT EXISTS (SELECT 1 FROM membership_plan WHERE plan_name = '月度会员' AND is_deleted = 0);

INSERT INTO membership_plan(plan_type, plan_name, description, price, original_price, validity_days, quota_tokens,
    left_label, right_label, sort_order, enabled)
SELECT 'MEMBER', '季度会员', '适合稳定长期陪伴使用', 99.00, 169.00, 90, 5000000, '初级代理', '返30%', 3, 1
WHERE NOT EXISTS (SELECT 1 FROM membership_plan WHERE plan_name = '季度会员' AND is_deleted = 0);

INSERT INTO platform_config(group_key, config_key, config_value)
VALUES ('membership', 'freeTrialQuota', '5')
ON DUPLICATE KEY UPDATE config_value = config_value;
