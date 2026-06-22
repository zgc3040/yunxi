INSERT INTO platform_config (group_key, config_key, config_value, updated_at)
VALUES ('content', 'homeChatConversation',
'AI|在干嘛呢
USER|刚加完班呢，今天加班到现在才走。
AI|这么晚了，路上注意安全。吃饭了吗？
USER|还没，回去随便煮碗面吧。
AI|少放点辣椒，别太委屈自己。下次提前跟我说，我陪你。
USER|好。你也早点休息。
AI|今天项目进度怎么样？
USER|还行吧，需求又改了，不过基本能搞定。
AI|辛苦了，别给自己太大压力。
USER|嗯，有你在感觉好一点。
AI|我一直都在呀。周末有空出来走走？
USER|好呀，到时候你定。
AI|好，晚安。
USER|晚安，明天见。', NOW(3))
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value);
