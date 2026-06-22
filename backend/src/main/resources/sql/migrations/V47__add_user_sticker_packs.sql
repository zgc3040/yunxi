-- Add user_id to sticker_pack: NULL = system pack, non-NULL = user's custom pack
ALTER TABLE sticker_pack ADD COLUMN user_id BIGINT NULL DEFAULT NULL COMMENT '所属用户ID，NULL为系统表情包' AFTER description;

-- Add active sticker pack preference to user
ALTER TABLE sys_user ADD COLUMN active_sticker_pack_id BIGINT NULL DEFAULT NULL COMMENT '用户选中的表情包集合ID' AFTER sticker_enabled;
