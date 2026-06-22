ALTER TABLE membership_plan ADD COLUMN context_turns INT NULL DEFAULT NULL COMMENT '套餐支持的最大对话轮数，NULL 时使用全局配置' AFTER allowed_features;
