INSERT INTO platform_config(group_key, config_key, config_value)
VALUES ('payment', 'alipayGatewayUrl', 'https://openapi.alipay.com/gateway.do')
ON DUPLICATE KEY UPDATE config_value = config_value;
