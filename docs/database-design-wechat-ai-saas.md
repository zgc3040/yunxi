# 微信 AI 陪伴 SaaS 数据库设计

## 核心关系

- `sys_user 1:N wechat_bot`：一个网站用户可以绑定或换绑微信 Bot，业务上通常只允许一个有效 Bot。
- `sys_user 1:N character`：用户可以创建多个角色，同一时间由 `is_active` 控制当前激活角色。
- `sys_user + character 1:N conversation`：会话按用户和角色隔离。
- `conversation 1:N chat_message`：消息按会话顺序追加。
- `sys_user 1:N user_memory`：记忆属于用户，`vector_id` 指向 PgVector 或外部向量库。
- `sys_user 1:N user_order`：用户可有多笔套餐订单，额度由有效订单或额度账户汇总。
- `sys_user 1:N active_task`：主动陪伴、提醒和定时问候任务。

## 核心查询与索引

- 手机号/账号登录：`sys_user.uk_sys_user_account`。
- 查询用户有效微信凭证：`wechat_bot.idx_wechat_bot_user_status`。
- 长轮询健康巡检：`wechat_bot.idx_wechat_bot_heartbeat`。
- 查询用户当前激活角色：`character.idx_character_user_active`。
- 查询用户与角色最近会话：`conversation.idx_conversation_user_character_update`。
- 拉取会话最近消息：`chat_message.idx_chat_message_conversation_time`。
- 记忆列表和后台管理：`user_memory.idx_user_memory_user_importance`、`idx_user_memory_user_time`。
- 查询有效套餐：`user_order.idx_user_order_user_status_expire`。
- 扫描待发送主动任务：`active_task.idx_active_task_status_trigger`。

## 大表分表建议

- `chat_message`：按月分表或按 `conversation_id` 哈希分表。早期建议先做按月归档表，例如 `chat_message_202606`，因为运营后台通常按时间查日志；规模上来后再叠加用户维度路由。
- `user_memory`：如果只存元数据，先按 `user_id` 哈希分表；向量本体仍放 PgVector/向量库。召回时先由向量库查 TopK，再回 MySQL 批量查元数据。
- 历史冷数据：超过 6-12 个月的 `chat_message` 可迁到归档库或对象存储，主库只保留近期上下文、账单和必要审计数据。

## 安全约束

- `sys_user.password_hash`：只保存加盐哈希，不保存明文密码；如需导出或日志打印必须脱敏。
- `wechat_bot.bot_token`：必须加密存储，应用读取后在内存中短时使用；日志禁止打印完整 Token。
- 所有表使用 `is_deleted` 逻辑删除，业务查询默认附带 `is_deleted = 0`。
