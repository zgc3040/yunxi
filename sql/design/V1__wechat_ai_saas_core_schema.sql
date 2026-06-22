-- 微信AI陪伴SaaS核心表结构设计
-- MySQL 8.0 + MyBatis-Plus
-- 注意：该文件是目标设计稿，不直接作为当前项目Flyway迁移执行，避免和早期表结构冲突。

CREATE TABLE IF NOT EXISTS sys_user (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  account VARCHAR(64) NOT NULL COMMENT '登录账号，手机号或内部账号',
  password_hash VARCHAR(255) NULL COMMENT '密码哈希，敏感字段：加盐哈希后加密/脱敏存储',
  nickname VARCHAR(64) NULL COMMENT '用户昵称',
  inviter_id BIGINT NULL COMMENT '邀请人用户ID',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1正常，0禁用',
  register_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '注册时间',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_sys_user_account (account),
  KEY idx_sys_user_inviter_id (inviter_id),
  KEY idx_sys_user_status_create_time (status, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

CREATE TABLE IF NOT EXISTS wechat_bot (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  user_id BIGINT NOT NULL COMMENT '用户ID',
  bot_token VARCHAR(1024) NOT NULL COMMENT '微信iLink Bot Token，敏感字段：加密存储',
  openid VARCHAR(128) NOT NULL COMMENT '微信openid或iLink用户标识',
  bind_time DATETIME(3) NOT NULL COMMENT '绑定时间',
  last_heartbeat DATETIME(3) NULL COMMENT '最后心跳时间',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1有效，0失效，2需重新授权',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_wechat_bot_openid_active (openid, is_deleted),
  KEY idx_wechat_bot_user_status (user_id, status, is_deleted),
  KEY idx_wechat_bot_heartbeat (status, last_heartbeat)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='微信凭证表';

CREATE TABLE IF NOT EXISTS `character` (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  user_id BIGINT NOT NULL DEFAULT 0 COMMENT '创建者用户ID，平台角色为0',
  character_name VARCHAR(80) NOT NULL COMMENT '角色名称',
  description VARCHAR(1000) NULL COMMENT '人设描述',
  system_prompt TEXT NOT NULL COMMENT '系统提示词',
  is_active TINYINT NOT NULL DEFAULT 0 COMMENT '是否激活：1激活，0未激活',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
  PRIMARY KEY (id),
  KEY idx_character_user_active (user_id, is_active, is_deleted),
  KEY idx_character_user_create_time (user_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色表';

CREATE TABLE IF NOT EXISTS conversation (
  conversation_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '会话ID',
  user_id BIGINT NOT NULL COMMENT '用户ID',
  character_id BIGINT NOT NULL COMMENT '角色ID',
  message_count INT NOT NULL DEFAULT 0 COMMENT '消息数',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
  PRIMARY KEY (conversation_id),
  KEY idx_conversation_user_character_update (user_id, character_id, update_time),
  KEY idx_conversation_character_update (character_id, update_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='会话表';

CREATE TABLE IF NOT EXISTS chat_message (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  conversation_id BIGINT NOT NULL COMMENT '会话ID',
  sender VARCHAR(20) NOT NULL COMMENT '发送方：USER、ASSISTANT、SYSTEM',
  content MEDIUMTEXT NOT NULL COMMENT '消息内容',
  token_cost INT NOT NULL DEFAULT 0 COMMENT 'token消耗',
  model VARCHAR(100) NULL COMMENT '模型名称',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
  PRIMARY KEY (id),
  KEY idx_chat_message_conversation_time (conversation_id, create_time),
  KEY idx_chat_message_time (create_time),
  KEY idx_chat_message_sender_time (sender, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='消息表';

CREATE TABLE IF NOT EXISTS user_memory (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  user_id BIGINT NOT NULL COMMENT '用户ID',
  memory_content TEXT NOT NULL COMMENT '记忆内容',
  vector_id VARCHAR(128) NOT NULL COMMENT '向量ID，指向PgVector/向量库记录',
  importance TINYINT NOT NULL DEFAULT 50 COMMENT '重要程度：1-100',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_memory_vector_id (vector_id),
  KEY idx_user_memory_user_importance (user_id, importance, is_deleted),
  KEY idx_user_memory_user_time (user_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户记忆表';

CREATE TABLE IF NOT EXISTS user_order (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  user_id BIGINT NOT NULL COMMENT '用户ID',
  package_type VARCHAR(40) NOT NULL COMMENT '套餐类型：MONTHLY、YEARLY、TOKEN_PACK等',
  amount DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '金额，单位元',
  expire_time DATETIME(3) NULL COMMENT '有效期截止时间',
  remaining_quota BIGINT NOT NULL DEFAULT 0 COMMENT '剩余额度，由后台按token或次数口径控制',
  pay_status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '支付状态：PENDING、PAID、CLOSED、REFUNDED',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
  PRIMARY KEY (id),
  KEY idx_user_order_user_status_expire (user_id, pay_status, expire_time),
  KEY idx_user_order_status_time (pay_status, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单表';

CREATE TABLE IF NOT EXISTS active_task (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  user_id BIGINT NOT NULL COMMENT '用户ID',
  trigger_time DATETIME(3) NOT NULL COMMENT '触发时间',
  message_content VARCHAR(2000) NOT NULL COMMENT '消息内容',
  send_status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '发送状态：PENDING、SENT、FAILED、CANCELLED',
  retry_count INT NOT NULL DEFAULT 0 COMMENT '重试次数',
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
  PRIMARY KEY (id),
  KEY idx_active_task_status_trigger (send_status, trigger_time, retry_count),
  KEY idx_active_task_user_time (user_id, trigger_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='主动消息任务表';
