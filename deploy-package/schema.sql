CREATE DATABASE IF NOT EXISTS yunxi_ai
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE yunxi_ai;

CREATE TABLE IF NOT EXISTS admin_account (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(50) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NULL DEFAULT NULL,
  UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='管理员账号表';

CREATE TABLE IF NOT EXISTS sys_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(50) NOT NULL COMMENT '登录用户名',
  mobile VARCHAR(20) NULL COMMENT '手机号，后续可选绑定',
  email VARCHAR(100) NULL COMMENT '邮箱，支持邮箱注册和登录',
  open_id VARCHAR(100) NULL COMMENT '微信 openId，后续可选绑定',
  nickname VARCHAR(50) NULL COMMENT '昵称，默认可等于用户名',
  avatar_url VARCHAR(500) NULL,
  password_hash VARCHAR(255) NOT NULL,
  member_level VARCHAR(30) NOT NULL DEFAULT 'FREE',
  member_expire_time DATETIME NULL,
  total_generate_count INT NOT NULL DEFAULT 0,
  remain_generate_count INT NOT NULL DEFAULT 0,
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1正常 0禁用',
  last_login_at DATETIME NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NULL DEFAULT NULL,
  UNIQUE KEY uk_username (username),
  UNIQUE KEY uk_mobile (mobile),
  UNIQUE KEY uk_email (email),
  UNIQUE KEY uk_open_id (open_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

CREATE TABLE IF NOT EXISTS ai_tool_category (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  code VARCHAR(50) NOT NULL COMMENT '分类编码，如 NEW_MEDIA',
  name VARCHAR(50) NOT NULL COMMENT '分类名称，如 新媒体运营',
  description VARCHAR(255) NULL,
  sort_order INT NOT NULL DEFAULT 0,
  enabled TINYINT NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NULL DEFAULT NULL,
  UNIQUE KEY uk_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI 工具分类表';

CREATE TABLE IF NOT EXISTS ai_tool (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  code VARCHAR(50) NOT NULL COMMENT '工具编码，如 ARTICLE_REWRITE',
  name VARCHAR(50) NOT NULL COMMENT '工具名称',
  description VARCHAR(255) NULL,
  icon VARCHAR(255) NULL,
  category VARCHAR(50) NOT NULL COMMENT '分类编码',
  model_code VARCHAR(50) NULL COMMENT '绑定的 AI 模型编码',
  input_schema TEXT NULL COMMENT '前端动态表单配置，保存 JSON 字符串',
  prompt_template TEXT NOT NULL COMMENT '提示词模板',
  sort_order INT NOT NULL DEFAULT 0,
  enabled TINYINT NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NULL DEFAULT NULL,
  UNIQUE KEY uk_code (code),
  KEY idx_category_sort (category, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI 工具表';

CREATE TABLE IF NOT EXISTS ai_model (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  code VARCHAR(50) NOT NULL COMMENT '模型配置编码',
  name VARCHAR(100) NOT NULL COMMENT '后台展示名称',
  provider VARCHAR(30) NOT NULL COMMENT 'MOCK/DEEPSEEK/OPENAI_COMPATIBLE/QWEN/DOUBAO',
  model_name VARCHAR(100) NOT NULL COMMENT '供应商模型名称',
  base_url VARCHAR(255) NULL COMMENT 'OpenAI 兼容接口地址',
  api_key TEXT NULL COMMENT '模型 API Key，仅后端调用使用',
  api_key_env VARCHAR(80) NULL COMMENT 'API Key 环境变量名，不直接保存密钥',
  temperature DECIMAL(4, 2) NULL COMMENT '模型温度，通常 0-2',
  max_tokens INT NULL COMMENT '最大输出 token',
  system_prompt TEXT NULL COMMENT '模型级系统提示词',
  sort_order INT NOT NULL DEFAULT 0,
  enabled TINYINT NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NULL DEFAULT NULL,
  UNIQUE KEY uk_code (code),
  KEY idx_enabled_sort (enabled, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI 模型配置表';

CREATE TABLE IF NOT EXISTS ai_provider (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  code VARCHAR(50) NOT NULL COMMENT '供应商编码',
  name VARCHAR(100) NOT NULL COMMENT '供应商名称',
  base_url VARCHAR(255) NULL COMMENT '默认 OpenAI 兼容接口地址',
  api_key_env VARCHAR(80) NULL COMMENT '默认 API Key 环境变量名',
  sort_order INT NOT NULL DEFAULT 0,
  enabled TINYINT NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NULL DEFAULT NULL,
  UNIQUE KEY uk_code (code),
  KEY idx_enabled_sort (enabled, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI 模型供应商配置表';

CREATE TABLE IF NOT EXISTS ai_generation_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  tool_code VARCHAR(50) NOT NULL,
  title VARCHAR(100) NULL,
  input_content MEDIUMTEXT NOT NULL,
  prompt_content MEDIUMTEXT NOT NULL,
  output_content MEDIUMTEXT NULL,
  model_name VARCHAR(100) NULL,
  token_usage INT NOT NULL DEFAULT 0,
  status VARCHAR(30) NOT NULL COMMENT 'PENDING/SUCCESS/FAILED',
  error_message VARCHAR(1000) NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NULL DEFAULT NULL,
  KEY idx_user_created (user_id, created_at),
  KEY idx_tool_code (tool_code),
  CONSTRAINT fk_generation_user FOREIGN KEY (user_id) REFERENCES sys_user (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI 生成记录表';

CREATE TABLE IF NOT EXISTS member_package (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255) NULL,
  price DECIMAL(10, 2) NOT NULL,
  original_price DECIMAL(10, 2) NULL,
  generate_count INT NOT NULL DEFAULT 0 COMMENT '套餐包含生成次数，-1表示不限次数',
  valid_days INT NOT NULL DEFAULT 30,
  badge_text VARCHAR(50) NULL,
  right_badge_text VARCHAR(50) NULL,
  sort_order INT NOT NULL DEFAULT 0,
  enabled TINYINT NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NULL DEFAULT NULL,
  UNIQUE KEY uk_name (name),
  KEY idx_enabled_sort (enabled, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='会员套餐表';

CREATE TABLE IF NOT EXISTS member_order (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  order_no VARCHAR(64) NOT NULL,
  user_id BIGINT NOT NULL,
  package_id BIGINT NOT NULL,
  package_type VARCHAR(20) NOT NULL,
  package_name VARCHAR(100) NOT NULL,
  pay_method VARCHAR(20) NOT NULL,
  amount DECIMAL(10, 2) NOT NULL,
  status VARCHAR(30) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/PAID/CLOSED/REFUNDED',
  pay_url VARCHAR(1000) NULL,
  third_trade_no VARCHAR(100) NULL,
  paid_at DATETIME NULL,
  benefits_granted_at DATETIME NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NULL DEFAULT NULL,
  UNIQUE KEY uk_order_no (order_no),
  KEY idx_user_created (user_id, created_at),
  KEY idx_status_created (status, created_at),
  CONSTRAINT fk_order_user FOREIGN KEY (user_id) REFERENCES sys_user (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='会员订单表';

CREATE TABLE IF NOT EXISTS profile_menu (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  code VARCHAR(50) NOT NULL,
  name VARCHAR(50) NOT NULL,
  icon VARCHAR(255) NULL,
  action_type VARCHAR(30) NOT NULL COMMENT 'ROUTE/LINK/CUSTOMER_SERVICE',
  action_value VARCHAR(500) NULL,
  sort_order INT NOT NULL DEFAULT 0,
  enabled TINYINT NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NULL DEFAULT NULL,
  UNIQUE KEY uk_code (code),
  KEY idx_enabled_sort (enabled, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='个人中心菜单配置表';

CREATE TABLE IF NOT EXISTS app_content (
  code VARCHAR(50) PRIMARY KEY,
  title VARCHAR(100) NOT NULL,
  content MEDIUMTEXT NOT NULL,
  updated_at TIMESTAMP NULL DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='前端内容配置表';

CREATE TABLE IF NOT EXISTS app_config (
  config_key VARCHAR(80) PRIMARY KEY,
  config_value MEDIUMTEXT NULL,
  updated_at TIMESTAMP NULL DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统配置表';

CREATE TABLE IF NOT EXISTS app_announcement (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  title VARCHAR(100) NOT NULL,
  content MEDIUMTEXT NOT NULL,
  enabled TINYINT NOT NULL DEFAULT 0 COMMENT '1发布 0草稿',
  sort_order INT NOT NULL DEFAULT 0,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NULL DEFAULT NULL,
  KEY idx_enabled_sort (enabled, sort_order, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='公告表';

CREATE TABLE IF NOT EXISTS email_verification_code (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    email VARCHAR(100) NOT NULL COMMENT '接收验证码的邮箱',
  scene VARCHAR(30) NOT NULL COMMENT '验证码场景',
  code_hash VARCHAR(255) NOT NULL COMMENT '验证码哈希',
  expires_at DATETIME NOT NULL COMMENT '过期时间',
  used_at DATETIME NULL COMMENT '使用时间',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_email_scene_created (email, scene, created_at),
    KEY idx_expires_at (expires_at)
  ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='邮箱验证码表';

CREATE TABLE IF NOT EXISTS sms_verification_code (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mobile VARCHAR(20) NOT NULL COMMENT '接收验证码的手机号',
    scene VARCHAR(30) NOT NULL COMMENT '验证码场景',
    code_hash VARCHAR(255) NOT NULL COMMENT '验证码哈希',
    expires_at DATETIME NOT NULL COMMENT '过期时间',
    used_at DATETIME NULL COMMENT '使用时间',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_mobile_scene_created (mobile, scene, created_at),
    KEY idx_expires_at (expires_at)
  ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='短信验证码表';
  
  CREATE TABLE IF NOT EXISTS user_feedback (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NULL,
  feedback_type VARCHAR(30) NOT NULL,
  content VARCHAR(1000) NOT NULL,
  contact VARCHAR(100) NULL,
  status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NULL DEFAULT NULL,
  KEY idx_status_created (status, created_at),
  KEY idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户反馈表';
