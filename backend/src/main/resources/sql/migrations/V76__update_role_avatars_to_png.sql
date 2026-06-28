-- Update platform role avatar URLs from SVG to PNG for better compatibility
UPDATE ai_role SET avatar_url = 'https://api.dicebear.com/9.x/fun-emoji/png?seed=orangecat' WHERE name = '小橘' AND role_source = 'PLATFORM';
UPDATE ai_role SET avatar_url = 'https://api.dicebear.com/9.x/notionists/png?seed=3002' WHERE name = '苏念' AND role_source = 'PLATFORM';
UPDATE ai_role SET avatar_url = 'https://api.dicebear.com/9.x/shapes/png?seed=echo' WHERE name = '回音' AND role_source = 'PLATFORM';
UPDATE ai_role SET avatar_url = 'https://api.dicebear.com/9.x/avataaars/png?seed=mirror42' WHERE name = '另一个我' AND role_source = 'PLATFORM';
UPDATE ai_role SET avatar_url = 'https://api.dicebear.com/9.x/notionists/png?seed=3003' WHERE name = '沈知意' AND role_source = 'PLATFORM';