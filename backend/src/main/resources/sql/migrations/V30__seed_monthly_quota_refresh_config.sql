-- 每月自动刷新免费额度配置
INSERT INTO platform_config (group_key, config_key, config_value, updated_at)
VALUES ('membership', 'monthlyQuotaRefreshEnabled', '0', NOW())
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value), updated_at = NOW();

INSERT INTO platform_config (group_key, config_key, config_value, updated_at)
VALUES ('membership', 'monthlyQuotaRefreshAmount', '50000', NOW())
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value), updated_at = NOW();
