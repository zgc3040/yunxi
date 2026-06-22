INSERT INTO platform_config(group_key, config_key, config_value)
VALUES
  ('content', 'privacyPolicy', '隐私政策\n\n我们会在提供 AI 陪伴、微信绑定、额度统计和邀请奖励服务时，处理必要的账号信息、绑定状态、订单记录和对话相关业务数据。\n\n我们会采取合理的安全措施保护你的信息。未经你的授权，我们不会将个人信息用于与本服务无关的用途。\n\n如需删除账号或处理个人信息相关请求，请通过平台客服或管理员渠道联系我们。'),
  ('content', 'serviceAgreement', '服务协议\n\n欢迎使用 The only。你需要确保提交的手机号、邀请码、角色设定和微信绑定行为真实、合法、合规。\n\n平台提供 AI 角色创建、微信绑定、额度订阅和邀请奖励等功能。AI 回复仅供陪伴与信息交流，不构成医疗、法律、金融等专业建议。\n\n请勿创建或传播违法违规、侵权、骚扰、欺诈等内容。平台有权对违规角色、账号或绑定关系进行限制或处理。')
ON DUPLICATE KEY UPDATE config_value = config_value;
