-- Content audit log table
CREATE TABLE IF NOT EXISTS content_audit_log (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  openid VARCHAR(200) NULL,
  content_type VARCHAR(20) NOT NULL COMMENT 'text/image/video/voice/ai_response',
  original_content TEXT NULL COMMENT 'Original text or summary',
  audit_result VARCHAR(20) NOT NULL COMMENT 'pass/warn/block',
  violation_type VARCHAR(100) NULL COMMENT 'sensitive_word/nsfw/spam/ad/ai_unsafe',
  violation_detail TEXT NULL COMMENT 'Matched words or detection details',
  media_path VARCHAR(500) NULL COMMENT 'Path to stored media for review',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_audit_user_id (user_id),
  KEY idx_audit_result (audit_result),
  KEY idx_audit_content_type (content_type),
  KEY idx_audit_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Sensitive word table
CREATE TABLE IF NOT EXISTS sensitive_word (
  id BIGINT NOT NULL AUTO_INCREMENT,
  word VARCHAR(200) NOT NULL,
  category VARCHAR(50) NOT NULL DEFAULT 'general' COMMENT 'general/political/porn/violence/spam/ad',
  enabled TINYINT(1) NOT NULL DEFAULT 1,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_word (word),
  KEY idx_category (category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Default sensitive words
INSERT IGNORE INTO sensitive_word (word, category) VALUES
('赌博', 'general'), ('博彩', 'general'), ('色情', 'porn'), ('裸体', 'porn'),
('约炮', 'porn'), ('一夜情', 'porn'), ('援交', 'porn'), ('毒品', 'violence'),
('冰毒', 'violence'), ('大麻', 'violence'), ('枪支', 'violence'), ('炸弹', 'violence'),
('代开发票', 'spam'), ('兼职刷单', 'spam'), ('日赚万元', 'spam'),
('加微信', 'spam'), ('免费领', 'spam'), ('政治敏感词示例', 'political');

-- Audit config
INSERT INTO platform_config (group_key, config_key, config_value, updated_at) VALUES
('contentAudit', 'enabled', 'true', NOW(3)),
('contentAudit', 'textAuditEnabled', 'true', NOW(3)),
('contentAudit', 'imageAuditEnabled', 'true', NOW(3)),
('contentAudit', 'aiResponseAuditEnabled', 'true', NOW(3)),
('contentAudit', 'autoBlockThreshold', '3', NOW(3)),
('contentAudit', 'mediaStoragePath', './audit_media', NOW(3))
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value), updated_at = VALUES(updated_at);
