ALTER TABLE ai_role
    ADD COLUMN public_id CHAR(36) NULL AFTER id;

UPDATE ai_role
SET public_id = UUID()
WHERE public_id IS NULL;

ALTER TABLE ai_role
    MODIFY COLUMN public_id CHAR(36) NOT NULL,
    ADD UNIQUE KEY uk_ai_role_public_id (public_id);
