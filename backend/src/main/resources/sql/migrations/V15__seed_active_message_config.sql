INSERT INTO platform_config(group_key, config_key, config_value)
VALUES
  ('activeMessage', 'enabled', 'true'),
  ('activeMessage', 'inactivityMinutes', '360'),
  ('activeMessage', 'cooldownMinutes', '360')
ON DUPLICATE KEY UPDATE config_value = config_value;
