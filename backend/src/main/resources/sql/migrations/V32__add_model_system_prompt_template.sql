ALTER TABLE ai_chat_model
  ADD COLUMN system_prompt_template TEXT NULL AFTER api_key;