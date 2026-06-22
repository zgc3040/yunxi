ALTER TABLE sticker_pack ADD COLUMN user_visible TINYINT NOT NULL DEFAULT 0 COMMENT '是否对用户端可见' AFTER enabled;
