INSERT INTO platform_config(group_key, config_key, config_value)
VALUES
  ('content', 'serviceAgreementTitle', '服务协议'),
  ('content', 'privacyPolicyTitle', '隐私政策'),
  ('content', 'userNoticeTitle', '用户须知'),
  ('content', 'userNotice', '用户须知\n\n请合理使用 AI 陪伴服务。角色回复由大模型生成，可能存在不准确或不完整内容，请勿将其作为医疗、法律、金融等专业建议。\n\n请勿提交违法违规、侵权、骚扰或包含敏感隐私的信息。绑定微信后，你可以在微信客户端与已激活角色互动。')
ON DUPLICATE KEY UPDATE config_value = config_value;
