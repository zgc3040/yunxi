INSERT INTO platform_config(group_key, config_key, config_value)
VALUES ('payment', 'wxpayMchId', '')
ON DUPLICATE KEY UPDATE config_value = config_value;

INSERT INTO platform_config(group_key, config_key, config_value)
VALUES ('payment', 'wxpayAppId', '')
ON DUPLICATE KEY UPDATE config_value = config_value;

INSERT INTO platform_config(group_key, config_key, config_value)
VALUES ('payment', 'wxpayPrivateKey', '')
ON DUPLICATE KEY UPDATE config_value = config_value;

INSERT INTO platform_config(group_key, config_key, config_value)
VALUES ('payment', 'wxpayMerchantSerialNumber', '')
ON DUPLICATE KEY UPDATE config_value = config_value;

INSERT INTO platform_config(group_key, config_key, config_value)
VALUES ('payment', 'wxpayApiV3Key', '')
ON DUPLICATE KEY UPDATE config_value = config_value;

INSERT INTO platform_config(group_key, config_key, config_value)
VALUES ('payment', 'wxpayNotifyUrl', '')
ON DUPLICATE KEY UPDATE config_value = config_value;