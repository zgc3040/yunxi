-- 将 AI 角色头像中的 DiceBear 外部 URL 改为本地代理路径
UPDATE ai_role
SET avatar_url = REPLACE(avatar_url, 'https://api.dicebear.com/9.x/', '/avatar/')
WHERE avatar_url LIKE 'https://api.dicebear.com/9.x/%';

-- 将平台配置中的 DiceBear URL 也一并替换
UPDATE platform_config
SET config_value = REPLACE(config_value, 'https://api.dicebear.com/9.x/', '/avatar/')
WHERE config_value LIKE 'https://api.dicebear.com/9.x/%';
