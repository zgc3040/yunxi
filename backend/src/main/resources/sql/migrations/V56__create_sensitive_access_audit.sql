CREATE TABLE IF NOT EXISTS sensitive_access_audit (
  id BIGINT NOT NULL AUTO_INCREMENT,
  operator_id BIGINT NULL,
  action VARCHAR(64) NOT NULL,
  request_path VARCHAR(255) NOT NULL,
  client_ip VARCHAR(64) NOT NULL,
  details VARCHAR(1000) NOT NULL DEFAULT '{}',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_sensitive_access_operator_time (operator_id, created_at),
  KEY idx_sensitive_access_action_time (action, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
