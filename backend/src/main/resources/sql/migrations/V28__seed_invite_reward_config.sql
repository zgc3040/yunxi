-- 邀请奖励会员时长配置
INSERT INTO platform_config (group_key, config_key, config_value, updated_at)
VALUES ('membership', 'inviteRewardDays', '30', NOW())
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value), updated_at = NOW();

INSERT INTO platform_config (group_key, config_key, config_value, updated_at)
VALUES ('membership', 'inviteRewardThreshold', '5', NOW())
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value), updated_at = NOW();

INSERT INTO platform_config (group_key, config_key, config_value, updated_at)
VALUES ('membership', 'inviteRewardEnabled', '1', NOW())
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value), updated_at = NOW();
