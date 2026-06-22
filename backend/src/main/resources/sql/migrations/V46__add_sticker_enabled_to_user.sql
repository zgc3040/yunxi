ALTER TABLE sys_user ADD COLUMN sticker_enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用表情包回复' AFTER youth_mode;
