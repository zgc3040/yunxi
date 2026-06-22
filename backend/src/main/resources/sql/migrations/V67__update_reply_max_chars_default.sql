-- Update replyMaxChars from 20 to 200 for smarter sentence-level truncation
UPDATE platform_config
SET config_value = '200'
WHERE group_key = 'chat' AND config_key = 'replyMaxChars';
