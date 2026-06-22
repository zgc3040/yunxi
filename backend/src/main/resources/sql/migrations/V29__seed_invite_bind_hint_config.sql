INSERT INTO platform_config (group_key, config_key, config_value, updated_at)
VALUES ('membership', 'inviteBindHint', '填写邀请码仅在注册三天内有效', NOW())
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value), updated_at = NOW();

INSERT INTO platform_config (group_key, config_key, config_value, updated_at)
VALUES ('membership', 'inviteCodeValidDays', '3', NOW())
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value), updated_at = NOW();
