INSERT INTO platform_config (group_key, config_key, config_value) VALUES
  ('mail', 'alertEnabled', 'true'),
  ('mail', 'alertCooldownMinutes', '5'),
  ('mail', 'dailySummaryEnabled', 'true')
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value);
