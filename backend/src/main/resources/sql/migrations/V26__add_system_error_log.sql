CREATE TABLE IF NOT EXISTS system_error_log (
  id BIGINT NOT NULL AUTO_INCREMENT,
  source VARCHAR(20) NOT NULL COMMENT 'frontend / backend',
  error_type VARCHAR(200) NULL,
  message TEXT NOT NULL,
  stack_trace TEXT NULL,
  request_url VARCHAR(500) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_system_error_log_source (source),
  KEY idx_system_error_log_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;