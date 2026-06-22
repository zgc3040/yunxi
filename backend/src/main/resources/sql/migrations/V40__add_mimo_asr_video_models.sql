-- Add MiMo V2.5 ASR (audio understanding) and MiMo V2.5 (video understanding) models
INSERT INTO ai_chat_model (model_key, display_name, provider, base_url, enabled, default_model)
VALUES
  ('mimo-v2.5-asr', 'MiMo V2.5 语音理解', 'xiaomi', 'https://token-plan-cn.xiaomimimo.com/v1', 1, 0),
  ('mimo-v2.5', 'MiMo V2.5 视频理解', 'xiaomi', 'https://token-plan-cn.xiaomimimo.com/v1', 1, 0);
