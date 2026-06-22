ALTER TABLE membership_plan ADD COLUMN allowed_features VARCHAR(200) NULL DEFAULT 'text,image,voice,video' AFTER enabled;

-- Existing plans get all features enabled by default
UPDATE membership_plan SET allowed_features = 'text,image,voice,video' WHERE allowed_features IS NULL;
