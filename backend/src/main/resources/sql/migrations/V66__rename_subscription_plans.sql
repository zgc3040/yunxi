-- Rename and update existing plans to 知遇/相守/长情 tiers
-- Keep existing IDs, just update names/prices/descriptions/quotas

-- Disable plans that don't fit the new 3-tier model
UPDATE membership_plan SET enabled = 0 WHERE is_deleted = 0 AND sort_order = 1;
UPDATE membership_plan SET enabled = 0 WHERE is_deleted = 0 AND sort_order >= 100 AND quota_tokens >= 50000000;

-- Use temporary sort_orders to avoid collision during rename
UPDATE membership_plan SET sort_order = 102 WHERE is_deleted = 0 AND sort_order = 2;
UPDATE membership_plan SET sort_order = 103 WHERE is_deleted = 0 AND sort_order = 3;

-- Monthly tier 1: 知遇 ¥29/月 (was 月度会员 at old sort_order=2)
UPDATE membership_plan SET
    plan_name = '知遇',
    description = '适配轻度日常闲聊，基础月度对话额度，每月刷新，额度不结转、不可预支',
    price = 29.00, original_price = NULL,
    validity_days = 30, quota_tokens = 1500000,
    left_label = '轻聊', right_label = '月付',
    sort_order = 1, enabled = 1,
    allowed_features = 'text,image,voice,video'
WHERE is_deleted = 0 AND sort_order = 102;

-- Monthly tier 2: 相守 ¥59/月 (was 季度会员 at old sort_order=3)
UPDATE membership_plan SET
    plan_name = '相守',
    description = '中高频聊天专属，月度额度为知遇 4-5 倍，每月自动刷新，额度当月失效无法留存',
    price = 59.00, original_price = NULL,
    validity_days = 30, quota_tokens = 7000000,
    left_label = '推荐', right_label = '月付',
    sort_order = 2, enabled = 1,
    allowed_features = 'text,image,voice,video'
WHERE is_deleted = 0 AND sort_order = 103;

-- Monthly tier 3: 长情 ¥99/月 (new plan)
INSERT INTO membership_plan(plan_type, plan_name, description, price, original_price, validity_days, quota_tokens,
    left_label, right_label, sort_order, enabled, allowed_features)
SELECT 'MEMBER', '长情', '重度深度对话专用，额度是知遇 10 倍，适合长时间沉浸式互动，月度额度当月清零',
    99.00, NULL, 30, 15000000, '深度', '月付', 3, 1, 'text,image,voice,video'
WHERE NOT EXISTS (SELECT 1 FROM membership_plan WHERE sort_order = 3 AND is_deleted = 0);

-- Yearly tier 1: 知遇年付 ¥189/年 (was 年度会员)
UPDATE membership_plan SET
    plan_name = '知遇',
    description = '适配轻度日常闲聊，基础年度对话额度，每月刷新，额度不结转、不可预支，立省 159 元',
    price = 189.00, original_price = 537.00,
    validity_days = 365, quota_tokens = 1500000,
    left_label = '省159', right_label = '年付',
    sort_order = 11, enabled = 1,
    allowed_features = 'text,image,voice,video'
WHERE is_deleted = 0 AND plan_name = '年度会员';

-- Yearly tier 2: 相守年付 ¥499/年 (new plan)
INSERT INTO membership_plan(plan_type, plan_name, description, price, original_price, validity_days, quota_tokens,
    left_label, right_label, sort_order, enabled, allowed_features)
SELECT 'MEMBER', '相守', '中高频聊天专属，年度额度为知遇 4-5 倍，每月自动刷新，额度当月失效无法留存，立省 209 元',
    499.00, 1208.00, 365, 7000000, '省209', '年付', 12, 1, 'text,image,voice,video'
WHERE NOT EXISTS (SELECT 1 FROM membership_plan WHERE sort_order = 12 AND is_deleted = 0);

-- Yearly tier 3: 长情年付 ¥999/年 (new plan)
INSERT INTO membership_plan(plan_type, plan_name, description, price, original_price, validity_days, quota_tokens,
    left_label, right_label, sort_order, enabled, allowed_features)
SELECT 'MEMBER', '长情', '重度深度对话专用，年度额度是知遇 10 倍，适合长时间沉浸式互动，月度额度当月清零，立省 189 元',
    999.00, 1377.00, 365, 15000000, '省189', '年付', 13, 1, 'text,image,voice,video'
WHERE NOT EXISTS (SELECT 1 FROM membership_plan WHERE sort_order = 13 AND is_deleted = 0);
