INSERT INTO platform_config (group_key, config_key, config_value) VALUES
  ('mail', 'alertEmail', '3040338722@qq.com')
ON DUPLICATE KEY UPDATE config_value = config_value;
