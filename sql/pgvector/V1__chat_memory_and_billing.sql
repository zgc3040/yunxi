CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE IF NOT EXISTS chat_memory (
  id BIGSERIAL PRIMARY KEY,
  user_id BIGINT NOT NULL,
  role_id BIGINT NOT NULL,
  source_message_id VARCHAR(128) NOT NULL,
  content TEXT NOT NULL,
  embedding VECTOR(1536) NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_chat_memory_user_role
  ON chat_memory(user_id, role_id);

CREATE INDEX IF NOT EXISTS idx_chat_memory_embedding
  ON chat_memory USING ivfflat (embedding vector_cosine_ops)
  WITH (lists = 100);

CREATE TABLE IF NOT EXISTS chat_conversation_log (
  id BIGSERIAL PRIMARY KEY,
  message_id VARCHAR(128) NOT NULL UNIQUE,
  user_id BIGINT NOT NULL,
  role_id BIGINT NOT NULL,
  openid VARCHAR(128) NOT NULL,
  user_message TEXT NOT NULL,
  assistant_message TEXT NOT NULL,
  model_name VARCHAR(128) NOT NULL,
  prompt_tokens INTEGER NOT NULL DEFAULT 0,
  completion_tokens INTEGER NOT NULL DEFAULT 0,
  total_tokens INTEGER NOT NULL DEFAULT 0,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS chat_token_bill (
  id BIGSERIAL PRIMARY KEY,
  message_id VARCHAR(128) NOT NULL,
  user_id BIGINT NOT NULL,
  role_id BIGINT NOT NULL,
  model_name VARCHAR(128) NOT NULL,
  prompt_tokens INTEGER NOT NULL DEFAULT 0,
  completion_tokens INTEGER NOT NULL DEFAULT 0,
  total_tokens INTEGER NOT NULL DEFAULT 0,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 记忆召回 SQL：
-- SELECT id, content, 1 - (embedding <=> :queryEmbedding::vector) AS score
-- FROM chat_memory
-- WHERE user_id = :userId AND role_id = :roleId
-- ORDER BY embedding <=> :queryEmbedding::vector
-- LIMIT 5;
