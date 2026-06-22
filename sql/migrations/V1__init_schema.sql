CREATE TABLE sys_user (
  id BIGINT NOT NULL AUTO_INCREMENT,
  phone VARCHAR(30) NULL,
  username VARCHAR(100) NULL,
  password_hash VARCHAR(255) NULL,
  nickname VARCHAR(100) NULL,
  role VARCHAR(30) NOT NULL DEFAULT 'USER',
  register_source VARCHAR(30) NOT NULL DEFAULT 'PHONE_SMS',
  last_login_at DATETIME(3) NULL,
  status TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_sys_user_phone (phone),
  UNIQUE KEY uk_sys_user_username (username),
  KEY idx_sys_user_role (role),
  KEY idx_sys_user_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE sms_code_log (
  id BIGINT NOT NULL AUTO_INCREMENT,
  phone VARCHAR(30) NOT NULL,
  scene VARCHAR(30) NOT NULL,
  request_id VARCHAR(128) NULL,
  send_status VARCHAR(30) NOT NULL,
  fail_reason VARCHAR(500) NULL,
  ip VARCHAR(64) NULL,
  user_agent VARCHAR(500) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_sms_code_log_phone_created_at (phone, created_at),
  KEY idx_sms_code_log_scene_created_at (scene, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE user_quota (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  total_quota INT NOT NULL DEFAULT 0,
  used_quota INT NOT NULL DEFAULT 0,
  remaining_quota INT NOT NULL DEFAULT 0,
  version INT NOT NULL DEFAULT 0,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_quota_user_id (user_id),
  KEY idx_user_quota_remaining_quota (remaining_quota)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE ai_role (
  id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL,
  avatar_url VARCHAR(500) NULL,
  description VARCHAR(1000) NULL,
  tags VARCHAR(500) NULL,
  creator_user_id BIGINT NULL,
  role_source VARCHAR(30) NOT NULL DEFAULT 'PLATFORM',
  visibility VARCHAR(30) NOT NULL DEFAULT 'PUBLIC',
  review_status VARCHAR(30) NOT NULL DEFAULT 'NONE',
  system_prompt TEXT NULL,
  character_config TEXT NULL,
  model_name VARCHAR(100) NULL,
  temperature DECIMAL(3,2) NULL,
  top_p DECIMAL(3,2) NULL,
  max_tokens INT NULL,
  prompt_version INT NOT NULL DEFAULT 1,
  status TINYINT NOT NULL DEFAULT 1,
  sort_order INT NOT NULL DEFAULT 0,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_ai_role_creator_user_id (creator_user_id),
  KEY idx_ai_role_source (role_source),
  KEY idx_ai_role_visibility_review (visibility, review_status),
  KEY idx_ai_role_status_sort (status, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE ai_role_version (
  id BIGINT NOT NULL AUTO_INCREMENT,
  role_id BIGINT NOT NULL,
  version INT NOT NULL,
  system_prompt TEXT NULL,
  character_config TEXT NULL,
  change_reason VARCHAR(500) NULL,
  created_by BIGINT NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_ai_role_version_role_version (role_id, version),
  KEY idx_ai_role_version_role_id (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE user_wechat_bind (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  wechat_openid VARCHAR(128) NOT NULL,
  role_id BIGINT NOT NULL,
  bind_scene_id VARCHAR(128) NOT NULL,
  status TINYINT NOT NULL DEFAULT 1,
  bound_at DATETIME(3) NOT NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_wechat_bind_scene_id (bind_scene_id),
  KEY idx_user_wechat_bind_user_id (user_id),
  KEY idx_user_wechat_bind_wechat_openid (wechat_openid),
  KEY idx_user_wechat_bind_role_id (role_id),
  KEY idx_user_wechat_bind_wechat_status (wechat_openid, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE bind_log (
  id BIGINT NOT NULL AUTO_INCREMENT,
  scene_id VARCHAR(128) NOT NULL,
  user_id BIGINT NOT NULL,
  wechat_openid VARCHAR(128) NULL,
  role_id BIGINT NOT NULL,
  status VARCHAR(30) NOT NULL,
  message VARCHAR(500) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_bind_log_scene_id (scene_id),
  KEY idx_bind_log_user_id_created_at (user_id, created_at),
  KEY idx_bind_log_status_created_at (status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE quota_deduct_log (
  id BIGINT NOT NULL AUTO_INCREMENT,
  event_id VARCHAR(128) NOT NULL,
  user_id BIGINT NOT NULL,
  wechat_openid VARCHAR(128) NOT NULL,
  role_id BIGINT NOT NULL,
  deduct_count INT NOT NULL DEFAULT 1,
  before_quota INT NULL,
  after_quota INT NULL,
  status VARCHAR(30) NOT NULL,
  fail_reason VARCHAR(500) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_quota_deduct_log_event_id (event_id),
  KEY idx_quota_deduct_log_user_id (user_id),
  KEY idx_quota_deduct_log_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE callback_log (
  id BIGINT NOT NULL AUTO_INCREMENT,
  callback_type VARCHAR(50) NOT NULL,
  event_id VARCHAR(128) NULL,
  request_body TEXT NULL,
  response_body TEXT NULL,
  status VARCHAR(30) NOT NULL,
  source_ip VARCHAR(64) NULL,
  nonce VARCHAR(128) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_callback_log_type_created_at (callback_type, created_at),
  KEY idx_callback_log_event_id (event_id),
  KEY idx_callback_log_nonce (nonce),
  KEY idx_callback_log_status_created_at (status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE role_review_log (
  id BIGINT NOT NULL AUTO_INCREMENT,
  role_id BIGINT NOT NULL,
  submit_user_id BIGINT NOT NULL,
  review_admin_id BIGINT NOT NULL,
  review_status VARCHAR(30) NOT NULL,
  review_remark VARCHAR(500) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_role_review_log_role_id (role_id),
  KEY idx_role_review_log_submit_user_id (submit_user_id),
  KEY idx_role_review_log_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE quota_adjust_log (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  operator_id BIGINT NOT NULL,
  delta INT NOT NULL,
  before_quota INT NOT NULL,
  after_quota INT NOT NULL,
  reason VARCHAR(500) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_quota_adjust_log_user_id_created_at (user_id, created_at),
  KEY idx_quota_adjust_log_operator_id_created_at (operator_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
