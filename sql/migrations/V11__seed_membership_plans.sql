UPDATE membership_plan
SET left_label = '长期', right_label = '省心续费'
WHERE plan_name = '季度会员' AND is_deleted = 0;

INSERT INTO membership_plan(plan_type, plan_name, description, price, original_price, validity_days, quota_tokens,
    left_label, right_label, sort_order, enabled)
SELECT 'MEMBER', '年度会员', '适合长期稳定陪伴与高频角色互动', 199.00, 399.00, 365, 12000000, '长期推荐', '限时优惠', 4, 1
WHERE NOT EXISTS (SELECT 1 FROM membership_plan WHERE plan_name = '年度会员' AND is_deleted = 0);

INSERT INTO membership_plan(plan_type, plan_name, description, price, original_price, validity_days, quota_tokens,
    left_label, right_label, sort_order, enabled)
SELECT 'MEMBER', '永久会员', '一次开通，长期保留会员权益与高额度', 599.00, 1999.00, 0, 50000000, '永久有效', '高额度', 5, 1
WHERE NOT EXISTS (SELECT 1 FROM membership_plan WHERE plan_name = '永久会员' AND is_deleted = 0);
