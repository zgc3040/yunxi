CREATE TABLE IF NOT EXISTS chat_memory (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    source_message_id VARCHAR(128) NOT NULL,
    content TEXT NOT NULL,
    embedding_json LONGTEXT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_chat_memory_source (user_id, role_id, source_message_id),
    KEY idx_chat_memory_user_role_created (user_id, role_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS chat_conversation_log (
    id BIGINT NOT NULL AUTO_INCREMENT,
    message_id VARCHAR(128) NOT NULL,
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    openid VARCHAR(128) NOT NULL,
    user_message TEXT NOT NULL,
    assistant_message TEXT NOT NULL,
    model_name VARCHAR(128) NOT NULL,
    prompt_tokens INT NOT NULL DEFAULT 0,
    completion_tokens INT NOT NULL DEFAULT 0,
    total_tokens INT NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_chat_conversation_message (message_id),
    KEY idx_chat_conversation_user_role_created (user_id, role_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS chat_token_bill (
    id BIGINT NOT NULL AUTO_INCREMENT,
    message_id VARCHAR(128) NOT NULL,
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    model_name VARCHAR(128) NOT NULL,
    prompt_tokens INT NOT NULL DEFAULT 0,
    completion_tokens INT NOT NULL DEFAULT 0,
    total_tokens INT NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_chat_token_bill_user_created (user_id, created_at),
    KEY idx_chat_token_bill_message (message_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO platform_config(group_key, config_key, config_value)
VALUES ('chat', 'replyMaxChars', '20')
ON DUPLICATE KEY UPDATE config_value = '20';
