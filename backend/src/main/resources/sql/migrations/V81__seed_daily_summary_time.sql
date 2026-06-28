INSERT INTO platform_config (group_key, config_key, config_value) VALUES
  ('mail', 'dailySummaryTime', '09:00')
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value);
