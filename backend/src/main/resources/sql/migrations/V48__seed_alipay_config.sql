INSERT INTO platform_config(group_key, config_key, config_value)
VALUES ('payment', 'alipayAppId', '')
ON DUPLICATE KEY UPDATE config_value = config_value;

INSERT INTO platform_config(group_key, config_key, config_value)
VALUES ('payment', 'alipayPrivateKey', '')
ON DUPLICATE KEY UPDATE config_value = config_value;

INSERT INTO platform_config(group_key, config_key, config_value)
VALUES ('payment', 'alipayAlipayPublicKey', '')
ON DUPLICATE KEY UPDATE config_value = config_value;

INSERT INTO platform_config(group_key, config_key, config_value)
VALUES ('payment', 'alipayNotifyUrl', '')
ON DUPLICATE KEY UPDATE config_value = config_value;

INSERT INTO platform_config(group_key, config_key, config_value)
VALUES ('payment', 'alipayReturnUrl', '')
ON DUPLICATE KEY UPDATE config_value = config_value;

INSERT INTO platform_config(group_key, config_key, config_value)
VALUES ('payment', 'alipaySandbox', 'true')
ON DUPLICATE KEY UPDATE config_value = config_value;

INSERT INTO platform_config(group_key, config_key, config_value)
VALUES ('payment', 'alipaySellerId', '')
ON DUPLICATE KEY UPDATE config_value = config_value;