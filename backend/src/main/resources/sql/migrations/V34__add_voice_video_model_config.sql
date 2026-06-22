INSERT INTO platform_config (group_key, config_key, config_value, updated_at) VALUES
('chat', 'voiceModelKey', 'mimo-v2.5-asr', NOW(3)),
('chat', 'videoModelKey', 'mimo-v2.5', NOW(3))
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value), updated_at = VALUES(updated_at);
