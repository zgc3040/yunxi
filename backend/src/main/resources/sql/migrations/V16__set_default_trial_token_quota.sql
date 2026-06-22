INSERT INTO platform_config(group_key, config_key, config_value)
VALUES ('membership', 'freeTrialQuota', '100000')
ON DUPLICATE KEY UPDATE
  config_value = CASE
    WHEN config_value IS NULL OR config_value = '' OR config_value = '5' THEN '100000'
    ELSE config_value
  END;
