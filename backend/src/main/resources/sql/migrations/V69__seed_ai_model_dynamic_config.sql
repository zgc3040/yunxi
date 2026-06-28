INSERT INTO platform_config (group_key, config_key, config_value)
SELECT 'ai_model', 'extraApiKeys', '' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM platform_config WHERE group_key = 'ai_model' AND config_key = 'extraApiKeys');

INSERT INTO platform_config (group_key, config_key, config_value)
SELECT 'ai_model', 'chatThreadPoolMax', '200' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM platform_config WHERE group_key = 'ai_model' AND config_key = 'chatThreadPoolMax');

INSERT INTO platform_config (group_key, config_key, config_value)
SELECT 'ai_model', 'chatThreadPoolCoreMax', '120' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM platform_config WHERE group_key = 'ai_model' AND config_key = 'chatThreadPoolCoreMax');
