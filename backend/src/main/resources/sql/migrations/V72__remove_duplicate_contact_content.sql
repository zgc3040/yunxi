-- Remove duplicate contact content (already covered by customer service config)
DELETE FROM platform_config WHERE group_key = 'content' AND config_key IN ('contactTitle', 'contact');