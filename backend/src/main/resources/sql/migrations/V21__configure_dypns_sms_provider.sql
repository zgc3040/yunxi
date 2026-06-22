INSERT INTO platform_config(group_key, config_key, config_value, updated_at)
VALUES
  ('sms', 'endpoint', 'https://dypnsapi.aliyuncs.com/', CURRENT_TIMESTAMP(3)),
  ('sms', 'countryCode', '86', CURRENT_TIMESTAMP(3)),
  ('sms', 'schemeName', '', CURRENT_TIMESTAMP(3)),
  ('sms', 'codeLength', '6', CURRENT_TIMESTAMP(3)),
  ('sms', 'intervalSeconds', '60', CURRENT_TIMESTAMP(3)),
  ('sms', 'returnVerifyCode', 'false', CURRENT_TIMESTAMP(3))
ON DUPLICATE KEY UPDATE
  config_value = VALUES(config_value),
  updated_at = VALUES(updated_at);
