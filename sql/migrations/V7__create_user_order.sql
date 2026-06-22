CREATE TABLE IF NOT EXISTS user_order (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  package_type VARCHAR(40) NOT NULL,
  amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  expire_time DATETIME(3) NULL,
  remaining_quota BIGINT NOT NULL DEFAULT 0,
  pay_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  is_deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_user_order_user_status_expire (user_id, pay_status, expire_time),
  KEY idx_user_order_status_time (pay_status, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
