CREATE TABLE IF NOT EXISTS ip_ban (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  ip          VARCHAR(64)  NOT NULL,
  ban_type    VARCHAR(16)  NOT NULL DEFAULT 'AUTO' COMMENT 'AUTO or MANUAL',
  reason      VARCHAR(255) DEFAULT NULL,
  ban_count   INT          NOT NULL DEFAULT 1 COMMENT 'how many times this IP has been banned',
  expires_at  DATETIME     DEFAULT NULL COMMENT 'null means permanent',
  status      VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE EXPIRED UNBANNED',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_by  VARCHAR(64)  NOT NULL DEFAULT 'system',
  INDEX idx_ip_ban_ip (ip),
  INDEX idx_ip_ban_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
