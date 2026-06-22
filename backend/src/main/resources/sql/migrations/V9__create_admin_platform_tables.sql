CREATE TABLE IF NOT EXISTS ai_chat_model (
  id BIGINT NOT NULL AUTO_INCREMENT,
  model_key VARCHAR(100) NOT NULL,
  display_name VARCHAR(100) NOT NULL,
  provider VARCHAR(60) NULL,
  base_url VARCHAR(500) NULL,
  enabled TINYINT NOT NULL DEFAULT 1,
  default_model TINYINT NOT NULL DEFAULT 0,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_ai_chat_model_key (model_key),
  KEY idx_ai_chat_model_enabled (enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO ai_chat_model(model_key, display_name, provider, base_url, enabled, default_model)
VALUES
  ('mimo-v2.5-pro', 'MiMo v2.5 Pro', 'xiaomi', 'https://api.xiaomimimo.com', 1, 1),
  ('deepseek-chat', 'DeepSeek Chat', 'deepseek', 'https://api.deepseek.com', 1, 0)
ON DUPLICATE KEY UPDATE display_name = VALUES(display_name);

CREATE TABLE IF NOT EXISTS platform_config (
  id BIGINT NOT NULL AUTO_INCREMENT,
  group_key VARCHAR(60) NOT NULL,
  config_key VARCHAR(100) NOT NULL,
  config_value TEXT NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_platform_config_group_key (group_key, config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS platform_announcement (
  id BIGINT NOT NULL AUTO_INCREMENT,
  title VARCHAR(120) NOT NULL,
  content VARCHAR(2000) NULL,
  enabled TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_platform_announcement_enabled (enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
