INSERT INTO platform_config (group_key, config_key, config_value, updated_at) VALUES
('replyMessages', 'bannedMessage', '账号已封禁，请联系客服', NOW(3)),
('replyMessages', 'unsupportedMediaMessage', '暂时不支持这种消息类型哦~', NOW(3)),
('replyMessages', 'insufficientQuotaMessage', '额度已耗尽，请前往平台充值或订阅后再继续聊天。', NOW(3)),
('replyMessages', 'imageErrorMessage', '图片识别出错了，平台正在加急抢修中~', NOW(3)),
('replyMessages', 'voiceErrorMessage', '语音识别出错了，平台正在加急抢修中~', NOW(3)),
('replyMessages', 'videoErrorMessage', '视频识别出错了，平台正在加急抢修中~', NOW(3)),
('replyMessages', 'imageUpgradeMessage', '图片理解功能需要升级会员套餐才能使用哦~', NOW(3)),
('replyMessages', 'voiceUpgradeMessage', '语音识别功能需要升级会员套餐才能使用哦~', NOW(3)),
('replyMessages', 'videoUpgradeMessage', '视频理解功能需要升级会员套餐才能使用哦~', NOW(3))
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value), updated_at = VALUES(updated_at);
