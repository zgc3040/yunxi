-- Adjust membership plan quotas to align with cost-profit analysis
-- Monthly plans: 50% profit margin, annual plans: 35% profit margin
-- MiMo-V2.5-Pro pricing: ¥3/M input, ¥6/M output, ~2,400 tokens/round

-- 知遇月卡 ¥29: 430万 tokens, ~60 rounds/day, 30 context turns
UPDATE membership_plan SET
    quota_tokens = 4300000,
    context_turns = 30,
    description = '适配轻度日常闲聊，月度 430 万 Token（约 60 轮/天），每月刷新，额度不结转、不可预支'
WHERE plan_name = '知遇' AND validity_days = 30 AND price = 29.00 AND is_deleted = 0;

-- 相守月卡 ¥59: 870万 tokens, ~121 rounds/day, 40 context turns
UPDATE membership_plan SET
    quota_tokens = 8700000,
    context_turns = 40,
    description = '中高频聊天专属，月度 870 万 Token（约 121 轮/天），每月自动刷新，额度当月失效无法留存'
WHERE plan_name = '相守' AND validity_days = 30 AND price = 59.00 AND is_deleted = 0;

-- 长情月卡 ¥99: 1470万 tokens, ~204 rounds/day, 50 context turns
UPDATE membership_plan SET
    quota_tokens = 14700000,
    context_turns = 50,
    description = '重度深度对话专用，月度 1470 万 Token（约 204 轮/天），适合长时间沉浸式互动，月度额度当月清零'
WHERE plan_name = '长情' AND validity_days = 30 AND price = 99.00 AND is_deleted = 0;

-- 知遇年卡 ¥189: 300万 tokens/month, ~42 rounds/day, 30 context turns
UPDATE membership_plan SET
    quota_tokens = 3000000,
    context_turns = 30,
    description = '适配轻度日常闲聊，月度 300 万 Token（约 42 轮/天），每月刷新，额度不结转、不可预支，立省 159 元'
WHERE plan_name = '知遇' AND validity_days = 365 AND price = 189.00 AND is_deleted = 0;

-- 相守年卡 ¥499: 800万 tokens/month, ~111 rounds/day, 40 context turns
UPDATE membership_plan SET
    quota_tokens = 8000000,
    context_turns = 40,
    description = '中高频聊天专属，月度 800 万 Token（约 111 轮/天），每月自动刷新，额度当月失效无法留存，立省 209 元'
WHERE plan_name = '相守' AND validity_days = 365 AND price = 499.00 AND is_deleted = 0;

-- 长情年卡 ¥999: 1600万 tokens/month, ~222 rounds/day, 50 context turns
UPDATE membership_plan SET
    quota_tokens = 16000000,
    context_turns = 50,
    description = '重度深度对话专用，月度 1600 万 Token（约 222 轮/天），适合长时间沉浸式互动，月度额度当月清零，立省 189 元'
WHERE plan_name = '长情' AND validity_days = 365 AND price = 999.00 AND is_deleted = 0;

-- 免费试用额度：100000 → 120,000 tokens（约 50 轮）
INSERT INTO platform_config(group_key, config_key, config_value)
VALUES ('membership', 'freeTrialQuota', '120000')
ON DUPLICATE KEY UPDATE config_value = '120000';