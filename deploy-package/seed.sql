USE yunxi_ai;

INSERT INTO ai_tool_category (code, name, description, sort_order, enabled)
VALUES
  ('HOME_CORE', '首页核心工具', '首页展示的核心 AI 工具', 10, 1),
  ('NEW_MEDIA', '新媒体运营', '小红书、公众号、知乎、朋友圈等新媒体文案工具', 20, 1),
  ('SHORT_VIDEO', '短视频创作', '短视频脚本、直播间话术等工具', 30, 1),
  ('ECOMMERCE', '电商卖货', '商品卖点、带货文案、闲鱼卖货等工具', 40, 1),
  ('LIVE_STREAM', '直播话术', '直播互动、无人直播、成交话术等工具', 50, 1)
ON DUPLICATE KEY UPDATE
  name = VALUES(name),
  description = VALUES(description),
  sort_order = VALUES(sort_order),
  enabled = VALUES(enabled);

INSERT INTO ai_model (code, name, provider, model_name, base_url, api_key, api_key_env, temperature, max_tokens, system_prompt, sort_order, enabled)
VALUES
  ('MOCK_DEFAULT', '开发环境 Mock', 'MOCK', 'mock-ai-provider', '', '', '', NULL, NULL, '', 10, 1),
  ('DEEPSEEK_CHAT', 'DeepSeek Chat', 'DEEPSEEK', 'deepseek-chat', 'https://api.deepseek.com', '', 'DEEPSEEK_API_KEY', 0.70, 2048, '', 20, 1),
  ('DEEPSEEK_REASONER', 'DeepSeek Reasoner', 'DEEPSEEK', 'deepseek-reasoner', 'https://api.deepseek.com', '', 'DEEPSEEK_API_KEY', 0.60, 4096, '', 30, 1)
ON DUPLICATE KEY UPDATE
  name = VALUES(name),
  provider = VALUES(provider),
  model_name = VALUES(model_name),
  base_url = VALUES(base_url),
  api_key_env = VALUES(api_key_env),
  temperature = VALUES(temperature),
  max_tokens = VALUES(max_tokens),
  system_prompt = VALUES(system_prompt),
  sort_order = VALUES(sort_order),
  enabled = VALUES(enabled);

INSERT INTO ai_tool (
  code,
  name,
  description,
  icon,
  category,
  input_schema,
  prompt_template,
  sort_order,
  enabled
)
VALUES
  (
    'ARTICLE_REWRITE',
    '文章改写',
    '输入文章，一键生成改写内容',
    '/icons/article.png',
    'HOME_CORE',
    '[{"field":"content","label":"原文内容","type":"textarea","required":true,"placeholder":"请输入需要改写的文章"},{"field":"style","label":"改写风格","type":"select","required":false,"options":["正式","口语","小红书","公众号"]},{"field":"wordCount","label":"目标字数","type":"number","required":false,"placeholder":"例如 800"}]',
    '你是一名专业的新媒体编辑，请将下面的文章改写为适合{style}风格发布的内容。要求：保留核心观点，避免大段重复表达，输出完整文章，不要解释过程。原文：{content}',
    10,
    1
  ),
  (
    'LINK_REWRITE',
    '链接改写',
    '支持多平台链接内容改写',
    '/icons/link.png',
    'HOME_CORE',
    '[{"field":"url","label":"文章链接","type":"input","required":true,"placeholder":"请输入文章链接"},{"field":"style","label":"改写风格","type":"select","required":false,"options":["正式","公众号","小红书","短视频口播"]}]',
    '你是一名自媒体编辑。请根据用户提供链接提取后的正文内容进行改写，不能编造原文没有的信息，保留事实和关键数据，输出标题和正文。链接或正文：{url}',
    20,
    1
  ),
  (
    'COPY_REWRITE',
    '文案改写',
    '输入文案，一键改写',
    '/icons/copy.png',
    'HOME_CORE',
    '[{"field":"content","label":"原文案","type":"textarea","required":true,"placeholder":"请输入需要改写的文案"},{"field":"tone","label":"语气","type":"select","required":false,"options":["自然","热情","专业","高级"]}]',
    '请将下面的文案改写得更有吸引力。语气：{tone}。要求保留原意，表达更自然，不要解释过程。原文案：{content}',
    30,
    1
  ),
  (
    'MULTI_ARTICLE_FUSION',
    '多文融合',
    '两篇同事件文章融合改写',
    '/icons/fusion.png',
    'HOME_CORE',
    '[{"field":"contents","label":"多篇文章内容","type":"textarea","required":true,"placeholder":"请粘贴多篇文章，用空行分隔"},{"field":"platform","label":"发布平台","type":"select","required":false,"options":["公众号","小红书","今日头条","知乎"]}]',
    '你是一名资深内容策划，请将以下多篇文章融合成一篇新的原创文章。要求提炼共同主题，合并重复信息，调整结构，不要直接拼接原文，输出标题和正文。发布平台：{platform}。文章内容：{contents}',
    40,
    1
  ),
  (
    'LINK_FUSION',
    '链接融合',
    '多篇链接内容融合改写',
    '/icons/link.png',
    'HOME_CORE',
    '[{"field":"links","label":"文章链接","type":"textarea","required":true,"placeholder":"请粘贴需要融合的文章链接或正文，可多条分行输入"},{"field":"platform","label":"发布平台","type":"select","required":false,"options":["公众号","小红书","今日头条","知乎"]}]',
    '你是一名资深内容策划，请将用户提供的多篇链接内容或正文融合成一篇新的原创文章。要求提炼共同主题，合并重复信息，调整结构，不要直接拼接原文，不编造原文没有的信息，输出标题和正文。发布平台：{platform}。链接或正文：{links}',
    50,
    1
  ),
  (
    'XIAOHONGSHU_CREATE',
    '小红书创作',
    '专业基于小红书风格生成文案',
    '/icons/xiaohongshu.png',
    'NEW_MEDIA',
    '[{"field":"topic","label":"创作主题","type":"textarea","required":true,"placeholder":"请输入你想创作的小红书主题"},{"field":"style","label":"文案风格","type":"select","required":false,"options":["种草","测评","干货","避坑"]}]',
    '请围绕主题“{topic}”创作一篇小红书文案。风格：{style}。要求包含吸引人的标题、正文、分段和话题标签。',
    10,
    1
  ),
  (
    'AD_CREATIVE',
    '广告创意',
    '输入想写的创意，生成广告文案',
    '/icons/ad.png',
    'NEW_MEDIA',
    '[{"field":"product","label":"产品或服务","type":"input","required":true,"placeholder":"请输入产品或服务名称"},{"field":"sellingPoint","label":"核心卖点","type":"textarea","required":true,"placeholder":"请输入核心卖点"}]',
    '请为“{product}”生成广告创意文案。核心卖点：{sellingPoint}。要求给出 5 条不同角度的广告文案。',
    20,
    1
  ),
  (
    'TOUTIAO_CREATE',
    '今日头条创作',
    '根据主题创作头条内容',
    '/icons/toutiao.png',
    'NEW_MEDIA',
    '[{"field":"topic","label":"主题","type":"input","required":true,"placeholder":"请输入创作主题"},{"field":"angle","label":"写作角度","type":"input","required":false,"placeholder":"例如 热点解读、观点分析"}]',
    '请根据主题“{topic}”创作一篇今日头条风格文章。写作角度：{angle}。要求标题吸引人，正文逻辑清晰。',
    30,
    1
  ),
  (
    'WECHAT_MP_COPY',
    '公众号文案',
    '一键生成公众号文章',
    '/icons/wechat-mp.png',
    'NEW_MEDIA',
    '[{"field":"topic","label":"主题","type":"input","required":true,"placeholder":"请输入公众号文章主题"},{"field":"audience","label":"目标读者","type":"input","required":false,"placeholder":"例如 宝妈、创业者、职场人"}]',
    '请围绕“{topic}”写一篇公众号文章。目标读者：{audience}。要求有标题、导语、正文小标题和结尾引导。',
    40,
    1
  ),
  (
    'ZHIHU_QA',
    '知乎问答',
    '知乎风格问答创作神器',
    '/icons/zhihu.png',
    'NEW_MEDIA',
    '[{"field":"question","label":"问题","type":"textarea","required":true,"placeholder":"请输入知乎问题"},{"field":"position","label":"回答立场","type":"input","required":false,"placeholder":"请输入回答立场"}]',
    '请用知乎风格回答问题：“{question}”。回答立场：{position}。要求观点明确，论证充分，语言自然。',
    50,
    1
  ),
  (
    'GROUP_BUYING_SCRIPT',
    '团购话术',
    '根据要求生成团购销售话术',
    '/icons/group-buying.png',
    'NEW_MEDIA',
    '[{"field":"product","label":"团购产品","type":"input","required":true,"placeholder":"请输入团购产品"},{"field":"price","label":"团购价格","type":"input","required":false,"placeholder":"请输入价格或优惠"}]',
    '请为团购产品“{product}”生成销售话术。价格优惠：{price}。要求突出稀缺性、优惠力度和下单引导。',
    60,
    1
  ),
  (
    'MOMENTS_COPY',
    '朋友圈文案',
    '输入关键词生成朋友圈文案',
    '/icons/moments.png',
    'NEW_MEDIA',
    '[{"field":"keywords","label":"关键词","type":"input","required":true,"placeholder":"请输入关键词"},{"field":"tone","label":"语气","type":"select","required":false,"options":["生活化","成交型","高级感","真实分享"]}]',
    '请根据关键词“{keywords}”生成朋友圈文案。语气：{tone}。要求自然真实，不要像硬广。',
    70,
    1
  ),
  (
    'UNMANNED_LIVE_SCRIPT',
    '无人直播话术',
    '根据产品生成无人直播循环话术',
    '/icons/unmanned-live.png',
    'LIVE_STREAM',
    '[{"field":"product","label":"产品","type":"input","required":true,"placeholder":"请输入直播产品"},{"field":"benefits","label":"卖点","type":"textarea","required":true,"placeholder":"请输入产品卖点"}]',
    '请为产品“{product}”生成无人直播循环话术。产品卖点：{benefits}。要求适合反复播放，包含欢迎、卖点、促单和催付。',
    80,
    1
  ),
  (
    'WEIBO_CREATE',
    '微博创作',
    '微博内容创作助手',
    '/icons/weibo.png',
    'NEW_MEDIA',
    '[{"field":"topic","label":"微博主题","type":"input","required":true,"placeholder":"请输入微博主题"},{"field":"style","label":"风格","type":"select","required":false,"options":["热点","轻松","观点","种草"]}]',
    '请围绕“{topic}”生成微博文案。风格：{style}。要求短小、有传播感，可带话题。',
    90,
    1
  ),
  (
    'KUAISHOU_COPY',
    '快手文案创作',
    '快手短视频文案创作',
    '/icons/kuaishou.png',
    'SHORT_VIDEO',
    '[{"field":"topic","label":"视频主题","type":"input","required":true,"placeholder":"请输入视频主题"},{"field":"audience","label":"目标人群","type":"input","required":false,"placeholder":"请输入目标人群"}]',
    '请生成快手短视频文案。主题：{topic}。目标人群：{audience}。要求接地气、有口播感。',
    100,
    1
  ),
  (
    'DOUYIN_COPY',
    '抖音文案创作',
    '抖音短视频文案创作',
    '/icons/douyin.png',
    'SHORT_VIDEO',
    '[{"field":"topic","label":"视频主题","type":"input","required":true,"placeholder":"请输入视频主题"},{"field":"hook","label":"开头钩子","type":"input","required":false,"placeholder":"请输入想强调的开头"}]',
    '请生成抖音短视频文案。主题：{topic}。开头钩子：{hook}。要求前三秒吸引注意，适合口播。',
    110,
    1
  ),
  (
    'XIAN_YU_SELL_COPY',
    '闲鱼卖货文案',
    '闲鱼商品卖点文案',
    '/icons/xianyu.png',
    'ECOMMERCE',
    '[{"field":"product","label":"商品名称","type":"input","required":true,"placeholder":"请输入商品名称"},{"field":"condition","label":"商品成色","type":"input","required":false,"placeholder":"例如 9成新、全新未拆"}]',
    '请为闲鱼商品“{product}”生成卖货文案。商品成色：{condition}。要求突出真实、性价比和交易引导。',
    120,
    1
  ),
  (
    'SHORT_VIDEO_SCRIPT',
    '短视频脚本',
    '帮你进行短视频脚本创作',
    '/icons/video-script.png',
    'SHORT_VIDEO',
    '[{"field":"topic","label":"视频主题","type":"input","required":true,"placeholder":"请输入视频主题"},{"field":"duration","label":"视频时长","type":"select","required":false,"options":["15秒","30秒","60秒","3分钟"]}]',
    '请围绕“{topic}”生成一个{duration}短视频脚本。要求包含镜头、口播、字幕和结尾引导。',
    130,
    1
  ),
  (
    'LIVE_ROOM_SCRIPT',
    '直播间话术',
    '帮你整理直播间互动话术',
    '/icons/live-room.png',
    'SHORT_VIDEO',
    '[{"field":"product","label":"直播产品","type":"input","required":true,"placeholder":"请输入直播产品"},{"field":"scene","label":"直播场景","type":"select","required":false,"options":["开场","互动","讲品","逼单","福利"]}]',
    '请为直播产品“{product}”生成直播间话术。场景：{scene}。要求自然、有互动感、能促进转化。',
    140,
    1
  )
ON DUPLICATE KEY UPDATE
  name = VALUES(name),
  description = VALUES(description),
  icon = VALUES(icon),
  category = VALUES(category),
  input_schema = VALUES(input_schema),
  prompt_template = VALUES(prompt_template),
  sort_order = VALUES(sort_order),
  enabled = VALUES(enabled);

UPDATE ai_tool SET model_code = 'MOCK_DEFAULT' WHERE model_code IS NULL OR model_code = '';

INSERT INTO member_package (
  name,
  description,
  price,
  original_price,
  generate_count,
  valid_days,
  badge_text,
  right_badge_text,
  sort_order,
  enabled
)
VALUES
  ('体验会员', '适合轻度体验 AI 改写', 9.90, 19.90, 50, 7, '体验', NULL, 10, 1),
  ('月度会员', '适合日常自媒体创作', 29.90, 59.90, 300, 30, '推荐', NULL, 20, 1),
  ('年度会员', '适合长期稳定内容生产', 199.00, 399.00, 5000, 365, '划算', NULL, 30, 1)
ON DUPLICATE KEY UPDATE
  description = VALUES(description),
  price = VALUES(price),
  original_price = VALUES(original_price),
  generate_count = VALUES(generate_count),
  valid_days = VALUES(valid_days),
  badge_text = VALUES(badge_text),
  right_badge_text = VALUES(right_badge_text),
  sort_order = VALUES(sort_order),
  enabled = VALUES(enabled);

INSERT INTO profile_menu (code, name, icon, action_type, action_value, sort_order, enabled)
VALUES
  ('CUSTOMER_SERVICE', '联系客服', '', 'ROUTE', '/customer-service', 10, 1),
  ('SETTINGS', '个人设置', '', 'ROUTE', '/settings', 20, 1),
  ('FEEDBACK', '意见反馈', '', 'ROUTE', '/feedback', 30, 1)
ON DUPLICATE KEY UPDATE
  name = VALUES(name),
  icon = VALUES(icon),
  action_type = VALUES(action_type),
  action_value = VALUES(action_value),
  sort_order = VALUES(sort_order),
  enabled = VALUES(enabled);

INSERT INTO app_content (code, title, content)
VALUES
  ('TERMS', '服务协议', '欢迎使用云羲AI。请在使用服务前仔细阅读本协议，继续使用即表示您已理解并同意本协议内容。'),
  ('PRIVACY', '隐私政策', '云羲AI重视您的隐私保护。我们会在提供服务所必需的范围内收集和使用信息，并采取合理措施保护您的数据安全。'),
  ('PAYMENT_AGREEMENT', '支付协议', '欢迎您使用本平台提供的虚拟产品服务！本协议是平台运营方与您之间关于您购买、使用平台虚拟产品的具有法律约束力的协议。请您务必审慎阅读、充分理解本协议各条款内容。\n\n当您点击“同意”或“支付”按钮，或以任何方式确认接受本协议并完成支付行为，即视为您已充分理解并同意接受本协议的全部内容。如您不同意本协议，请您立即停止购买行为。\n\n第一条 定义\n1.1 云羲AI平台，包括但不限于其网站、移动应用程序、小程序及其他客户端。\n1.2 虚拟产品：指您通过平台支付法定货币后获得的、仅限于在平台内使用的非实物产品，包括但不限于虚拟货币、虚拟道具、数字内容、增值服务以及其他由平台或第三方开发者提供的虚拟产品。\n\n第二条 协议范围与变更\n2.1 本协议内容同时包括平台已经发布或将来可能发布的各类规则、规范、公告、通知等，上述内容均为本协议不可分割的组成部分，与本协议具有同等法律效力。\n2.2 平台有权根据法律法规变化、运营策略调整等原因修改本协议。修改后的协议会按法定程序在平台公布或以其他合理方式通知您。\n\n第三条 购买与支付\n3.1 您可通过平台指定的官方支付渠道购买虚拟产品。请您务必使用官方渠道，切勿轻信任何第三方代充服务，否则因此造成的损失由您自行承担。\n3.2 价格与汇率以支付页面实时显示为准。平台有权根据运营情况调整价格或兑换比例，但调整前已完成的交易不受影响。\n3.3 支付成功后，相应虚拟产品将发放至您的平台账户。支付成功即视为您与平台之间的购买合同成立并生效。\n\n第四条 退款与售后\n4.1 虚拟产品具有特殊属性，除法律法规另有规定或平台技术原因导致您未收到虚拟产品、无法按约定正常使用外，交易完成后不支持退款。\n4.2 如支付成功但权益未到账，请及时联系平台客服处理。'),
  ('REWARD_RULES', '奖励说明', '1、奖励订单仅展示平台发放的奖励，包括后台手动奖励和系统自动奖励。\n2、客户开通会员产生的分成收入，请在收入明细中查看。\n3、奖励金额计入可提现收入，提现规则以平台页面展示为准。')
ON DUPLICATE KEY UPDATE
  code = VALUES(code);

INSERT INTO app_config (config_key, config_value)
VALUES
  ('customer_service_qr_url', ''),
  ('customer_service_time', '09:00 - 12:00 至 13:30 - 18:00'),
  ('customer_service_tip', '请勿着急，客服会在第一时间处理。'),
  ('free_trial_generate_count', '10'),
  ('login_logo_url', ''),
  ('password_login_enabled', '1'),
  ('mobile_login_enabled', '1'),
  ('wechat_login_enabled', '1'),
  ('wechat_login_icon', ''),
  ('account_login_icon', '/icons/account-login.png'),
  ('mobile_login_icon', '/icons/mobile-login.png'),
  ('sms_enabled', '0'),
  ('sms_provider', 'ALIYUN_DYPNS'),
  ('sms_endpoint', 'https://dypnsapi.aliyuncs.com/'),
  ('sms_access_key_id', ''),
  ('sms_access_key_secret', ''),
  ('sms_sign_name', '速通互联验证码'),
  ('sms_template_code', '100001'),
  ('sms_code_expire_minutes', '10')
ON DUPLICATE KEY UPDATE
  config_key = VALUES(config_key);
