INSERT INTO platform_config (group_key, config_key, config_value, updated_at) VALUES
('contentAudit', 'autoBlockEnabled', 'false', NOW(3))
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value), updated_at = VALUES(updated_at);
