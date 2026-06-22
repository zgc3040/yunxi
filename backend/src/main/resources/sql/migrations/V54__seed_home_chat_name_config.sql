INSERT INTO platform_config (group_key, config_key, config_value, updated_at)
VALUES ('content', 'homeChatName', '沈知序', NOW(3))
ON DUPLICATE KEY UPDATE config_value = config_value;