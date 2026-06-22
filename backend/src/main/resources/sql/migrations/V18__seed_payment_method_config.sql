INSERT INTO platform_config(group_key, config_key, config_value)
VALUES ('payment', 'wechatEnabled', 'true')
ON DUPLICATE KEY UPDATE config_value = config_value;

INSERT INTO platform_config(group_key, config_key, config_value)
VALUES ('payment', 'wechatIconUrl', '')
ON DUPLICATE KEY UPDATE config_value = config_value;

INSERT INTO platform_config(group_key, config_key, config_value)
VALUES ('payment', 'alipayEnabled', 'true')
ON DUPLICATE KEY UPDATE config_value = config_value;

INSERT INTO platform_config(group_key, config_key, config_value)
VALUES ('payment', 'alipayIconUrl', '')
ON DUPLICATE KEY UPDATE config_value = config_value;

INSERT INTO platform_config(group_key, config_key, config_value)
VALUES ('payment', 'alipayGatewayUrl', 'https://openapi.alipay.com/gateway.do')
ON DUPLICATE KEY UPDATE config_value = config_value;
