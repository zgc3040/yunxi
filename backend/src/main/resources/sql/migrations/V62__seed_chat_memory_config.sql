INSERT INTO platform_config(group_key, config_key, config_value)
VALUES ('chat', 'maxPromptChars', '20000')
ON DUPLICATE KEY UPDATE config_value = config_value;

INSERT INTO platform_config(group_key, config_key, config_value)
VALUES ('chat', 'maxContextTurns', '40')
ON DUPLICATE KEY UPDATE config_value = config_value;
