# AI 角色平台开发文档

## 1. 项目简介

本项目用于开发一个 AI 陪伴角色平台网站。用户既可以选择平台预置角色，也可以创建自己的专属陪伴角色。用户在网页端选择或创建角色后，系统为当前网站用户和所选角色生成专属微信 iLink Bot 绑定二维码。用户使用微信 iLink Bot 扫码完成绑定后，网页实时展示绑定结果与剩余额度。

微信端不在网页内聊天，而是通过 WECHAT_ILINK 网关接入微信 iLink Bot。用户在微信端发起对话时，后端根据「网站用户 - 微信用户 - 角色」绑定关系自动加载对应角色人设、系统提示词和模型参数。对话成功完成后扣减用户额度，对话异常时不扣减。

系统同时提供管理员后台，用于管理角色、用户、额度、统计数据和各类日志。

## 2. 目标与边界

### 2.1 建设目标

- 支持用户浏览角色、查看角色详情、扫码绑定角色、查询个人剩余额度。
- 支持用户自定义 AI 陪伴角色，包含角色名称、头像、简介、性格、人设和对话风格。
- 支持平台预置角色与用户私有角色共存。
- 支持一人一码绑定，二维码 5 分钟有效，二维码不可共用。
- 支持微信 iLink Bot 自动识别用户绑定角色并加载角色配置。
- 支持对话成功扣减额度、异常不扣减，且扣减逻辑全局幂等。
- 支持管理员管理角色、用户额度、数据统计和日志审计。

### 2.2 不在当前范围

- 用户前台不实现网页聊天功能。
- 暂不支持 WECHAT_ILINK 多实例部署。
- 暂不支持同一微信用户多角色并行会话，默认一个微信用户当前绑定一个有效角色。
- 暂不实现复杂 RBAC，仅区分普通用户与管理员。

## 3. 技术栈

### 3.1 后端

- Spring Boot
- MySQL
- Redis
- MyBatis-Plus 或 Spring Data JPA，按团队习惯选择
- Spring Security + JWT 或 Session，按前后端部署方式确定

### 3.2 前端

- 用户端：Vue 3 + Vite + Element Plus
- 管理端：Vue 3 + Vite + Element Plus / Vue Admin Template

### 3.3 对接组件

- WECHAT_ILINK 网关
- 微信 iLink Bot
- 单实例部署
- 临时绑定态、幂等锁、轮询状态缓存存放 Redis

### 3.4 技术选型建议

#### MVP 阶段建议

- 后端优先使用单体 Spring Boot，不建议一开始拆微服务。当前业务核心是绑定、角色、额度和 WECHAT_ILINK 回调，单体更利于快速闭环和排查问题。
- ORM 建议使用 MyBatis-Plus。该项目管理后台 CRUD 较多，MyBatis-Plus 可以减少样板代码，同时保留复杂 SQL 的可控性。
- 用户端和管理端使用两个独立 Vue 3 项目。后期可以分别部署到用户域名和管理域名，例如 `www.example.com` 与 `admin.example.com`。
- 用户端不做聊天，所以绑定状态用轮询即可，不必引入 WebSocket。轮询间隔 2 秒，二维码过期后停止。
- Redis 只承担临时状态、幂等锁、短期缓存，不保存核心业务事实。核心事实必须落 MySQL。
- 图片和头像不要直接存数据库，建议使用对象存储。开发期可以先用本地文件或 MinIO，线上再切换云对象存储。

#### 中长期建议

- 如果后续支持网页聊天、实时消息或主动推送，再引入 WebSocket / SSE。
- 如果角色数量、对话日志和统计量很大，统计数据可以后续拆到 ClickHouse / Elasticsearch；MVP 先用 MySQL 聚合即可。
- 如果后续有付费、套餐、订单，额度系统需要升级为账户流水模型，不只维护一个剩余数字。
- 如果用户自定义角色开放公开分享，需要增加审核流、举报流和内容安全策略。
- 如果陪伴角色需要长期记忆，可以新增记忆服务或向量库；MVP 不建议一开始引入，先做短期上下文和基础用户画像。

## 4. 角色与权限

### 4.1 普通用户

- 使用手机号验证码登录。
- 手机号首次登录时自动完成注册。
- 浏览角色列表。
- 查看角色详情。
- 创建、编辑、删除自己的自定义角色。
- 选择平台角色或自定义角色进行绑定。
- 生成当前用户专属绑定二维码。
- 查询绑定状态。
- 查看个人剩余额度。

### 4.2 管理员

- 使用管理员账号密码登录管理后台。
- 新增、编辑、启用、禁用角色。
- 审核用户公开角色。
- 查看和处理异常角色配置。
- 查看用户列表、用户微信绑定关系、用户所属角色。
- 手动调整用户额度。
- 查看角色绑定量、活跃度、额度消耗统计。
- 查询绑定日志、扣减日志、异常日志。

## 5. 核心业务流程

### 5.1 手机号验证码登录流程

1. 用户在网站输入手机号。
2. 前端请求发送短信验证码。
3. 后端校验手机号格式和发送频率。
4. 后端生成 6 位验证码，写入 Redis，过期时间建议 5 分钟。
5. 后端调用短信服务商发送验证码。
6. 用户输入验证码并提交登录。
7. 后端校验验证码。
8. 如果手机号已存在，直接登录。
9. 如果手机号不存在，自动创建用户、初始化用户额度账户，并完成首次登录。
10. 后端返回登录 token 和用户基础信息。

### 5.2 用户扫码绑定流程

1. 用户登录网站。
2. 用户进入角色列表或角色详情页。
3. 用户点击「绑定」。
4. 后端校验用户状态、角色状态和额度账户。
5. 后端生成唯一 `scene_id`，写入 Redis，过期时间 5 分钟。
6. 后端调用 WECHAT_ILINK 或二维码生成服务，返回专属二维码地址。
7. 前端弹窗展示二维码，并开始轮询绑定状态。
8. 用户使用微信 iLink Bot 扫码。
9. WECHAT_ILINK 回调后端绑定成功接口。
10. 后端根据 `scene_id` 建立「网站用户 - 微信用户 - 角色」绑定关系。
11. 前端轮询到绑定成功状态，展示绑定结果和剩余额度。

### 5.3 用户自定义角色流程

1. 用户登录网站。
2. 用户进入「创建角色」页面。
3. 用户填写角色名称、头像、简介、性格、人设、说话风格、关系设定等信息。
4. 后端校验字段长度、敏感词、提示词安全规则。
5. 系统根据用户填写内容生成结构化角色配置和最终系统提示词。
6. 如果角色仅自己可见，保存后可直接使用。
7. 如果用户选择公开分享，角色进入审核状态。
8. 管理员审核通过后，该角色出现在公共角色列表。
9. 用户可选择该自定义角色生成绑定二维码。

### 5.4 微信对话扣减流程

1. 微信用户向 iLink Bot 发送消息。
2. WECHAT_ILINK 网关根据微信用户标识请求后端获取角色配置。
3. 后端查询当前有效绑定关系。
4. 后端返回角色系统提示词、模型参数和用户额度状态。
5. WECHAT_ILINK 执行 AI 对话。
6. 对话成功完成后，WECHAT_ILINK 回调后端扣减额度接口。
7. 后端根据回调事件唯一标识做幂等校验。
8. 后端检查额度余额。
9. 扣减成功后写入额度日志。
10. 对话异常时，WECHAT_ILINK 回调异常接口，后端只记录异常日志，不扣减额度。

### 5.5 管理员操作流程

1. 管理员登录后台。
2. 管理员维护角色配置。
3. 管理员审核用户提交的公开角色。
4. 管理员查看用户与绑定关系。
5. 管理员按需调整用户额度。
6. 管理员查看统计数据和日志，用于排查绑定、扣减、对话异常问题。

## 6. 功能模块设计

### 6.1 用户前台

#### 6.1.1 角色展示

- 角色列表。
- 角色详情。
- 角色状态过滤，仅展示启用角色。
- 支持平台预置角色和用户自己的私有角色。
- 公共角色列表只展示审核通过的公开角色。
- 展示字段建议：
  - 角色名称
  - 角色头像
  - 角色简介
  - 角色标签
  - 剩余额度提示

#### 6.1.2 自定义角色

- 创建角色。
- 编辑自己的角色。
- 删除或停用自己的角色。
- 选择角色可见性：
  - `PRIVATE`：仅自己可见，保存后可直接绑定。
  - `PUBLIC_PENDING`：申请公开，等待管理员审核。
  - `PUBLIC`：审核通过后公开展示。
- 自定义字段建议：
  - 角色名称
  - 角色头像
  - 一句话简介
  - 角色性格
  - 角色背景
  - 和用户的关系设定
  - 说话风格
  - 禁止事项或边界
- 后端根据上述字段拼装系统提示词，不建议前端直接让普通用户编辑完整系统提示词。
- 用户自定义角色需要字段长度限制、敏感词检查和基础提示词注入防护。

#### 6.1.3 扫码绑定

- 按用户和角色生成唯一 `scene_id`。
- `scene_id` 只允许当前登录用户使用。
- 二维码有效期 5 分钟。
- 绑定成功后立即失效。
- 二维码过期后前端提示用户重新生成。
- 同一用户短时间重复生成时，可以让旧二维码失效，保留最新二维码。

#### 6.1.4 绑定状态轮询

- 前端轮询间隔建议 2 秒。
- 二维码有效期内持续轮询。
- 轮询状态：
  - `PENDING`：待扫码
  - `BOUND`：绑定成功
  - `EXPIRED`：二维码过期
- `CANCELLED`：二维码已作废
- `FAILED`：绑定失败

#### 6.1.5 额度查看

- 展示个人剩余对话次数。
- 额度不足时提示联系管理员或购买扩展额度，具体商业流程后续确定。

### 6.2 管理员后台

#### 6.2.1 角色管理

- 新增角色。
- 编辑角色。
- 启用 / 禁用角色。
- 查看角色来源：平台创建 / 用户创建。
- 审核用户申请公开的自定义角色。
- 配置字段：
  - 名称
  - 头像
  - 描述
  - 标签
  - 系统提示词
  - 模型名称
  - temperature
  - top_p
  - max_tokens
  - 排序值
  - 公开状态
  - 审核状态

#### 6.2.2 用户管理

- 查询全站用户。
- 查看绑定微信账号。
- 查看当前绑定角色。
- 查看剩余额度。
- 手动增加或减少额度。
- 禁用异常用户，预留用户状态字段。

#### 6.2.3 数据统计

- 角色绑定量。
- 用户活跃度。
- 额度消耗量。
- 每日新增绑定数。
- 每日对话成功数。
- 每日对话异常数。

#### 6.2.4 日志查询

- 绑定日志。
- 额度扣减日志。
- WECHAT_ILINK 回调日志。
- 对话异常日志。
- 管理员额度调整日志。
- 角色创建和审核日志。

### 6.3 后端通用能力

#### 6.3.1 手机号验证码登录

- 普通用户只使用手机号验证码登录，不单独设置密码。
- 手机号首次登录时自动创建 `sys_user`。
- 首次注册成功后自动初始化 `user_quota`。
- 验证码有效期建议 5 分钟。
- 同一手机号发送验证码需要限频，例如 60 秒内不可重复发送。
- 同一手机号每日发送次数需要限制，例如每天最多 10 次。
- 验证码校验成功后立即删除 Redis 中的验证码，防止重复使用。
- 登录成功后返回 JWT 或 Session Cookie。

#### 6.3.2 绑定逻辑

- 建立「网站用户 - 微信用户 - 角色」关联。
- `scene_id` 必须绑定用户、角色、过期时间和状态。
- 绑定成功回调必须幂等。
- 同一微信用户重复绑定时，建议策略为更新到最新角色，并记录历史日志。
- 同一网站用户重复绑定角色时，建议策略为覆盖旧有效绑定。

#### 6.3.3 额度管理

- 每个用户拥有独立额度账户。
- 对话成功才扣减。
- 对话失败、超时、模型异常、网关异常不扣减。
- 扣减接口必须使用事件唯一 ID 做幂等。
- 额度不足时不允许继续对话，WECHAT_ILINK 侧应收到明确错误码。

#### 6.3.4 iLink Bot 适配

- 根据微信用户标识查询有效绑定。
- 自动注入角色系统提示词。
- 自动返回模型参数。
- 对未绑定用户返回未绑定状态，引导用户访问网页扫码绑定。
- 对额度不足用户返回额度不足状态。

#### 6.3.5 自定义角色安全

- 普通用户只填写结构化角色字段，不直接控制最终系统提示词模板。
- 后端使用固定模板拼装角色提示词，避免用户绕过平台规则。
- 对角色名称、简介、人设、说话风格做长度限制和敏感词检查。
- 对申请公开的角色增加管理员审核。
- 管理员可下架违规角色，下架后该角色不可继续被新绑定。
- 角色配置建议保留版本号，便于追踪对话时使用的具体人设版本。

## 7. 系统架构

```mermaid
flowchart LR
    U["网站用户"] --> FE["用户端 Vue3"]
    A["管理员"] --> ADMIN["管理端 Vue3"]
    FE --> API["Spring Boot API"]
    ADMIN --> API
    API --> DB["MySQL"]
    API --> R["Redis"]
    W["微信 iLink Bot"] --> OC["WECHAT_ILINK 网关"]
    OC --> API
    API --> OC
```

## 8. 数据库设计

### 8.1 ai_role：角色信息

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | bigint | 主键 |
| name | varchar(100) | 角色名称 |
| avatar_url | varchar(500) | 角色头像 |
| description | varchar(1000) | 角色描述 |
| tags | varchar(500) | 标签，逗号分隔或 JSON |
| creator_user_id | bigint | 创建用户 ID，平台角色可为空 |
| role_source | varchar(30) | `PLATFORM` / `USER_CUSTOM` |
| visibility | varchar(30) | `PRIVATE` / `PUBLIC_PENDING` / `PUBLIC` |
| review_status | varchar(30) | `NONE` / `PENDING` / `APPROVED` / `REJECTED` |
| system_prompt | text | 系统提示词 |
| character_config | text | 结构化角色配置 JSON |
| model_name | varchar(100) | 模型名称 |
| temperature | decimal(3,2) | 温度参数 |
| top_p | decimal(3,2) | top_p 参数 |
| max_tokens | int | 最大输出 token |
| prompt_version | int | 提示词版本 |
| status | tinyint | 1 启用，0 禁用 |
| sort_order | int | 排序 |
| created_at | datetime | 创建时间 |
| updated_at | datetime | 更新时间 |

建议索引：

- 普通索引：`idx_creator_user_id(creator_user_id)`
- 普通索引：`idx_role_source(role_source)`
- 普通索引：`idx_visibility_review(visibility, review_status)`

### 8.1.1 ai_role_version：角色版本记录，建议补充

用户自定义角色和平台角色都可能频繁调整。为了排查对话问题，建议保留角色版本快照。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | bigint | 主键 |
| role_id | bigint | 角色 ID |
| version | int | 版本号 |
| system_prompt | text | 当前版本系统提示词 |
| character_config | text | 当前版本结构化配置 JSON |
| change_reason | varchar(500) | 修改原因 |
| created_by | bigint | 修改人 |
| created_at | datetime | 创建时间 |

### 8.2 sys_user：网站用户

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | bigint | 主键 |
| phone | varchar(30) | 手机号，普通用户登录唯一标识 |
| username | varchar(100) | 管理员登录账号，普通用户可为空 |
| password_hash | varchar(255) | 管理员密码哈希，普通用户可为空 |
| nickname | varchar(100) | 昵称 |
| role | varchar(30) | `USER` / `ADMIN` |
| register_source | varchar(30) | `PHONE_SMS` / `ADMIN_CREATE` |
| last_login_at | datetime | 最近登录时间 |
| status | tinyint | 1 正常，0 禁用 |
| created_at | datetime | 创建时间 |
| updated_at | datetime | 更新时间 |

建议索引：

- 唯一索引：`uk_phone(phone)`
- 唯一索引：`uk_username(username)`

说明：

- 普通用户使用手机号验证码登录，首次登录自动注册。
- 管理员使用 `username + password` 登录，不依赖短信验证码。
- 如果数据库不允许多个 `NULL` 唯一值，需要根据实际数据库版本调整唯一索引策略。

### 8.2.1 sms_code_log：短信验证码日志，建议补充

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | bigint | 主键 |
| phone | varchar(30) | 手机号 |
| scene | varchar(30) | `LOGIN` |
| request_id | varchar(128) | 短信服务商请求 ID |
| send_status | varchar(30) | `SUCCESS` / `FAILED` |
| fail_reason | varchar(500) | 失败原因 |
| ip | varchar(64) | 请求 IP |
| user_agent | varchar(500) | User-Agent |
| created_at | datetime | 创建时间 |

### 8.3 user_wechat_bind：用户微信角色绑定关系

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | bigint | 主键 |
| user_id | bigint | 网站用户 ID |
| wechat_openid | varchar(128) | 微信用户标识 |
| role_id | bigint | 角色 ID |
| bind_scene_id | varchar(128) | 绑定 scene_id |
| status | tinyint | 1 有效，0 失效 |
| bound_at | datetime | 绑定时间 |
| created_at | datetime | 创建时间 |
| updated_at | datetime | 更新时间 |

建议索引：

- 唯一索引：`uk_scene_id(bind_scene_id)`
- 普通索引：`idx_user_id(user_id)`
- 普通索引：`idx_wechat_openid(wechat_openid)`
- 业务唯一索引可选：`uk_wechat_active(wechat_openid, status)`，如果数据库不方便表达条件唯一，则在业务层保证同一微信用户只有一条有效绑定。

### 8.3.1 bind_scene：二维码绑定场景

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| scene_id | varchar(128) | 绑定场景 ID |
| user_id | bigint | 网站用户 ID |
| role_id | bigint | 角色 ID |
| status | varchar(30) | `PENDING` / `BOUND` / `EXPIRED` / `CANCELLED` / `FAILED` |
| wechat_openid | varchar(128) | 绑定成功后的微信用户标识 |
| message | varchar(500) | 状态说明 |
| created_at | datetime | 创建时间 |
| expires_at | datetime | 过期时间 |
| bound_at | datetime | 绑定成功时间 |
| updated_at | datetime | 更新时间 |

### 8.4 user_quota：用户额度账户

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | bigint | 主键 |
| user_id | bigint | 网站用户 ID |
| total_quota | int | 总额度 |
| used_quota | int | 已用额度 |
| remaining_quota | int | 剩余额度 |
| version | int | 乐观锁版本号 |
| created_at | datetime | 创建时间 |
| updated_at | datetime | 更新时间 |

建议约束：

- 唯一索引：`uk_user_id(user_id)`
- 扣减时使用 `remaining_quota > 0` 条件更新，避免并发超扣。

### 8.5 quota_deduct_log：额度扣减日志

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | bigint | 主键 |
| event_id | varchar(128) | WECHAT_ILINK 对话事件 ID |
| user_id | bigint | 网站用户 ID |
| wechat_openid | varchar(128) | 微信用户标识 |
| role_id | bigint | 角色 ID |
| deduct_count | int | 扣减次数，默认 1 |
| before_quota | int | 扣减前额度 |
| after_quota | int | 扣减后额度 |
| status | varchar(30) | `SUCCESS` / `DUPLICATE` / `FAILED` |
| fail_reason | varchar(500) | 失败原因 |
| created_at | datetime | 创建时间 |

建议索引：

- 唯一索引：`uk_event_id(event_id)`
- 普通索引：`idx_user_id(user_id)`
- 普通索引：`idx_created_at(created_at)`

### 8.6 bind_log：绑定日志，建议补充

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | bigint | 主键 |
| scene_id | varchar(128) | 绑定 scene_id |
| user_id | bigint | 网站用户 ID |
| wechat_openid | varchar(128) | 微信用户标识 |
| role_id | bigint | 角色 ID |
| status | varchar(30) | `PENDING` / `BOUND` / `EXPIRED` / `FAILED` |
| message | varchar(500) | 说明 |
| created_at | datetime | 创建时间 |

### 8.7 callback_log：WECHAT_ILINK 回调日志，建议补充

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | bigint | 主键 |
| callback_type | varchar(50) | 回调类型 |
| event_id | varchar(128) | 事件 ID |
| request_body | text | 请求体 |
| response_body | text | 响应体 |
| status | varchar(30) | 处理状态 |
| source_ip | varchar(64) | 请求来源 IP |
| nonce | varchar(128) | 回调随机串，用于排查重放 |
| created_at | datetime | 创建时间 |

### 8.8 role_review_log：角色审核日志，建议补充

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | bigint | 主键 |
| role_id | bigint | 角色 ID |
| submit_user_id | bigint | 提交用户 ID |
| review_admin_id | bigint | 审核管理员 ID |
| review_status | varchar(30) | `APPROVED` / `REJECTED` |
| review_remark | varchar(500) | 审核备注 |
| created_at | datetime | 创建时间 |

### 8.9 quota_adjust_log：额度调整日志，建议补充

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | bigint | 主键 |
| user_id | bigint | 被调整用户 ID |
| operator_id | bigint | 操作管理员 ID |
| delta | int | 调整额度，正数增加，负数减少 |
| before_quota | int | 调整前剩余额度 |
| after_quota | int | 调整后剩余额度 |
| reason | varchar(500) | 调整原因 |
| created_at | datetime | 创建时间 |

## 9. Redis 设计

### 9.1 手机号验证码

Key：

```text
sms:login:code:{phone}
```

Value：

```json
{
  "code": "123456",
  "scene": "LOGIN",
  "createdAt": "2026-06-12T12:00:00"
}
```

TTL：5 分钟。

### 9.2 短信发送频率限制

Key：

```text
sms:login:limit:minute:{phone}
```

TTL：60 秒。

用途：限制同一手机号 60 秒内只能发送一次。

Key：

```text
sms:login:limit:day:{phone}:{yyyyMMdd}
```

TTL：当天剩余时间。

用途：限制同一手机号每日发送次数，例如每天最多 10 次。

### 9.3 绑定二维码状态

Key：

```text
bind:scene:{scene_id}
```

Value：

```json
{
  "sceneId": "xxx",
  "userId": 10001,
  "roleId": 20001,
  "status": "PENDING",
  "createdAt": "2026-06-12T12:00:00",
  "expiresAt": "2026-06-12T12:05:00"
}
```

TTL：5 分钟。

### 9.4 用户当前有效二维码

Key：

```text
bind:user:latest:{user_id}
```

Value：

```text
scene_id
```

TTL：5 分钟。

用途：同一用户重复生成二维码时，将旧 `scene_id` 标记为 `CANCELLED` 或直接让轮询返回已作废。

### 9.5 回调幂等锁

Key：

```text
idem:callback:{event_id}
```

TTL：建议 24 小时或更长，最终以 MySQL 唯一索引兜底。

### 9.6 扣减锁

Key：

```text
lock:quota:deduct:{event_id}
```

TTL：建议 30 秒。

用途：防止同一事件并发进入扣减逻辑。最终仍以 `quota_deduct_log.event_id` 唯一索引兜底。

## 10. 接口设计

统一返回结构建议：

```json
{
  "code": 0,
  "message": "OK",
  "data": {}
}
```

### 10.1 用户端接口

#### 发送登录验证码

```http
POST /api/user/auth/sms-code
Content-Type: application/json

{
  "phone": "13800138000"
}
```

响应：

```json
{
  "code": 0,
  "message": "OK",
  "data": {
    "expiresIn": 300,
    "retryAfter": 60
  }
}
```

说明：

- 用于普通用户手机号登录。
- 后端需要校验手机号格式、发送频率、每日发送次数。
- 开发环境可以返回固定验证码或写入日志，生产环境必须接入短信服务商。

#### 手机号验证码登录

```http
POST /api/user/auth/login
Content-Type: application/json

{
  "phone": "13800138000",
  "code": "123456"
}
```

响应：

```json
{
  "code": 0,
  "data": {
    "token": "jwt_token",
    "isNewUser": true,
    "user": {
      "id": 10001,
      "phone": "13800138000",
      "nickname": "用户38000",
      "role": "USER"
    },
    "quota": {
      "remainingQuota": 20
    }
  }
}
```

说明：

- 验证码正确且手机号不存在时，后端自动创建用户并初始化额度。
- 验证码正确且手机号已存在时，直接登录。
- 验证码登录成功后删除 Redis 验证码。

#### 获取当前用户

```http
GET /api/user/auth/me
```

#### 退出登录

```http
POST /api/user/auth/logout
```

#### 获取角色列表

```http
GET /api/user/roles
```

响应：

```json
{
  "code": 0,
  "data": [
    {
      "id": 1,
      "name": "温柔陪伴者",
      "avatarUrl": "https://example.com/avatar.png",
      "description": "适合日常陪伴与情绪支持",
      "tags": ["陪伴", "温柔"]
    }
  ]
}
```

#### 获取角色详情

```http
GET /api/user/roles/{roleId}
```

#### 创建自定义角色

```http
POST /api/user/roles/custom
Content-Type: application/json

{
  "name": "晚安陪伴者",
  "avatarUrl": "https://example.com/avatar.png",
  "description": "适合睡前聊天和情绪陪伴",
  "tags": ["陪伴", "睡前"],
  "personality": "温柔、耐心、稳定",
  "background": "长期陪伴用户成长的虚拟朋友",
  "relationship": "朋友",
  "speakingStyle": "自然、轻声、不过度说教",
  "boundaries": "不提供医疗诊断，不诱导用户依赖",
  "visibility": "PRIVATE"
}
```

响应：

```json
{
  "code": 0,
  "data": {
    "roleId": 1001,
    "reviewStatus": "NONE"
  }
}
```

#### 修改自定义角色

```http
PUT /api/user/roles/custom/{roleId}
```

说明：

- 只能修改自己创建的角色。
- 如果角色已公开，修改后建议重新进入审核状态。

#### 删除或停用自定义角色

```http
DELETE /api/user/roles/custom/{roleId}
```

#### 提交角色公开审核

```http
POST /api/user/roles/custom/{roleId}/submit-review
```

#### 生成绑定二维码

```http
POST /api/user/bind/qrcode
Content-Type: application/json

{
  "roleId": 1
}
```

响应：

```json
{
  "code": 0,
  "data": {
    "sceneId": "SCENE_20260612_xxx",
    "qrCodeUrl": "https://example.com/qrcode.png",
    "expiresIn": 300
  }
}
```

#### 查询绑定状态

```http
GET /api/user/bind/status?sceneId=SCENE_20260612_xxx
```

响应：

```json
{
  "code": 0,
  "data": {
    "sceneId": "SCENE_20260612_xxx",
    "status": "BOUND",
    "roleId": 1,
    "remainingQuota": 20
  }
}
```

#### 查询个人额度

```http
GET /api/user/quota
```

响应：

```json
{
  "code": 0,
  "data": {
    "totalQuota": 100,
    "usedQuota": 80,
    "remainingQuota": 20
  }
}
```

### 10.2 管理后台接口

#### 管理员登录

```http
POST /api/admin/auth/login
Content-Type: application/json

{
  "username": "admin",
  "password": "password"
}
```

说明：

- 管理员后台使用账号密码登录。
- 管理员账号不走手机号验证码注册。
- 初始管理员账号通过初始化 SQL、环境变量或安装脚本创建。

#### 角色 CRUD

```http
GET    /api/admin/roles
POST   /api/admin/roles
GET    /api/admin/roles/{roleId}
PUT    /api/admin/roles/{roleId}
DELETE /api/admin/roles/{roleId}
PUT    /api/admin/roles/{roleId}/status
```

#### 用户公开角色审核

```http
GET  /api/admin/roles/reviews
POST /api/admin/roles/{roleId}/review
Content-Type: application/json

{
  "reviewStatus": "APPROVED",
  "reviewRemark": "内容合规"
}
```

审核规则：

- `APPROVED`：角色进入公开列表。
- `REJECTED`：角色保持私有或退回修改，不进入公开列表。
- 审核通过后的角色如果再次修改，需要重新审核。

#### 用户列表查询

```http
GET /api/admin/users
```

支持查询参数：

- `keyword`
- `roleId`
- `bindStatus`
- `page`
- `pageSize`

#### 修改用户额度

```http
POST /api/admin/users/{userId}/quota/adjust
Content-Type: application/json

{
  "delta": 10,
  "reason": "后台手动增加额度"
}
```

#### 日志查询

```http
GET /api/admin/logs/bind
GET /api/admin/logs/quota
GET /api/admin/logs/callback
GET /api/admin/logs/error
```

#### 统计数据查询

```http
GET /api/admin/statistics/overview
GET /api/admin/statistics/roles
GET /api/admin/statistics/quota
GET /api/admin/statistics/activity
```

### 10.3 WECHAT_ILINK 回调接口

所有 WECHAT_ILINK 回调接口建议增加签名校验：

- Header：`X-WECHAT_ILINK-Timestamp`
- Header：`X-WECHAT_ILINK-Nonce`
- Header：`X-WECHAT_ILINK-Signature`

签名内容建议：

```text
hex(HMAC_SHA256(secret, timestamp + "." + nonce + "." + rawBody))
```

签名校验要求：

- `X-WECHAT_ILINK-Timestamp` 使用 Unix 秒级时间戳。
- `X-WECHAT_ILINK-Nonce` 必须为一次性随机字符串，服务端在签名有效期内防重放。
- `X-WECHAT_ILINK-Signature` 使用小写十六进制 HMAC-SHA256，允许兼容 `sha256=` 前缀。
- 服务端默认签名有效期 300 秒，生产环境通过 `WECHAT_ILINK_CALLBACK_SECRET` 配置独立密钥。

#### 绑定成功回调

```http
POST /api/WECHAT_ILINK/callback/bind-success
Content-Type: application/json

{
  "eventId": "evt_bind_001",
  "sceneId": "SCENE_20260612_xxx",
  "wechatOpenid": "openid_xxx",
  "boundAt": "2026-06-12T12:01:00"
}
```

处理要求：

- 校验签名。
- 校验 `eventId` 幂等。
- 校验 `sceneId` 存在、未过期、状态为 `PENDING`。
- 写入或更新绑定关系。
- 更新 Redis 状态为 `BOUND`。
- 写入绑定日志。

#### 获取角色上下文

```http
POST /api/WECHAT_ILINK/context
Content-Type: application/json

{
  "wechatOpenid": "openid_xxx",
  "conversationId": "conv_001"
}
```

响应：

```json
{
  "code": 0,
  "data": {
    "bindStatus": "BOUND",
    "quotaStatus": "AVAILABLE",
    "userId": 10001,
    "roleId": 1,
    "systemPrompt": "你是一个温柔的陪伴型角色...",
    "modelParams": {
      "modelName": "gpt-4.1-mini",
      "temperature": 0.7,
      "topP": 0.9,
      "maxTokens": 1000
    },
    "remainingQuota": 20
  }
}
```

#### 对话完成额度扣减回调

```http
POST /api/WECHAT_ILINK/callback/conversation-completed
Content-Type: application/json

{
  "eventId": "evt_msg_001",
  "wechatOpenid": "openid_xxx",
  "conversationId": "conv_001",
  "messageId": "msg_001",
  "success": true,
  "completedAt": "2026-06-12T12:03:00"
}
```

处理要求：

- 校验签名。
- 校验 `eventId` 幂等。
- 查询微信绑定关系。
- 检查用户额度。
- 使用条件更新扣减额度。
- 写入扣减日志。
- 幂等重复请求直接返回成功，不重复扣减。

#### 对话异常回调

```http
POST /api/WECHAT_ILINK/callback/conversation-failed
Content-Type: application/json

{
  "eventId": "evt_fail_001",
  "wechatOpenid": "openid_xxx",
  "conversationId": "conv_001",
  "messageId": "msg_001",
  "errorCode": "MODEL_TIMEOUT",
  "errorMessage": "model request timeout",
  "failedAt": "2026-06-12T12:03:00"
}
```

处理要求：

- 校验签名。
- 记录异常日志。
- 不扣减额度。
- 同一异常事件重复回调时幂等记录。

## 11. 状态码建议

| code | 含义 |
| --- | --- |
| 0 | 成功 |
| 40001 | 未登录或登录过期 |
| 40003 | 无权限 |
| 40010 | 手机号格式错误 |
| 40011 | 验证码错误 |
| 40012 | 验证码已过期 |
| 40013 | 验证码发送过于频繁 |
| 40014 | 当日验证码发送次数已达上限 |
| 41001 | 角色不存在 |
| 41002 | 角色已禁用 |
| 41003 | 角色无访问权限 |
| 41004 | 角色待审核 |
| 41005 | 角色审核未通过 |
| 42001 | 二维码已过期 |
| 42002 | 绑定场景不存在 |
| 42003 | 绑定场景已使用 |
| 43001 | 微信用户未绑定 |
| 44001 | 额度不足 |
| 45001 | 回调签名无效 |
| 45002 | 重复回调 |
| 50000 | 系统异常 |

## 12. 幂等与并发规则

### 12.1 绑定回调幂等

- 使用 `eventId` 作为回调幂等 ID。
- 使用 `scene_id` 作为绑定业务唯一 ID。
- Redis 先快速判断状态，MySQL 唯一索引最终兜底。
- 如果回调重复到达，返回成功状态，不重复创建绑定关系。

### 12.2 扣减额度幂等

- 使用 WECHAT_ILINK 传入的 `eventId` 作为扣减唯一事件 ID。
- `quota_deduct_log.event_id` 设置唯一索引。
- 扣减前先写入或检查日志。
- 扣减额度使用条件更新：

```sql
UPDATE user_quota
SET remaining_quota = remaining_quota - 1,
    used_quota = used_quota + 1,
    version = version + 1,
    updated_at = NOW()
WHERE user_id = ?
  AND remaining_quota > 0;
```

- 更新行数为 1 表示扣减成功。
- 更新行数为 0 表示额度不足或账户异常。

### 12.3 二维码一人一码

- `scene_id` 必须包含用户 ID、角色 ID、随机数或雪花 ID，不可预测。
- Redis 中 `scene_id` 绑定当前登录用户。
- 查询绑定状态时校验当前登录用户是否等于 `scene_id` 所属用户。
- WECHAT_ILINK 回调只认 `scene_id`，不允许前端传微信用户标识。

## 13. 安全设计

- 手机号验证码接口必须做频率限制、每日次数限制和 IP 风控。
- 验证码只能使用一次，登录成功后立即删除。
- 验证码不在生产日志中明文输出。
- 管理员后台不开放短信验证码自动注册。
- 管理后台接口必须校验管理员权限。
- WECHAT_ILINK 回调必须做签名校验、时间戳校验和 nonce 防重放。
- `system_prompt` 仅管理员可查看和编辑，用户前台不直接返回完整提示词。
- 所有用户输入做长度限制和基础敏感字符处理。
- 日志中避免记录明文密码、密钥、完整 token。
- 管理员调整额度必须记录操作人、调整前后值和原因。

## 14. 前端页面规划

### 14.1 用户端页面

- 手机号验证码登录页。
- 角色列表页。
- 角色详情页。
- 我的角色页。
- 创建 / 编辑角色页。
- 绑定二维码弹窗。
- 个人额度页或顶部额度展示。

### 14.2 管理端页面

- 管理员账号密码登录页。
- 仪表盘。
- 角色管理页。
- 角色审核页。
- 用户管理页。
- 额度调整弹窗。
- 绑定日志页。
- 额度扣减日志页。
- 异常日志页。
- 统计分析页。

## 15. 后端模块规划

建议按以下模块划分：

```text
com.yunxi.airole
  auth
  user
  role
  roleReview
  bind
  quota
  WECHAT_ILINK
  safety
  admin
  statistics
  common
```

模块职责：

- `auth`：登录、鉴权、用户上下文。
- `role`：角色查询和管理。
- `roleReview`：用户公开角色审核。
- `bind`：二维码生成、绑定状态、绑定关系维护。
- `quota`：额度账户、扣减、调整、日志。
- `WECHAT_ILINK`：WECHAT_ILINK 回调、签名校验、上下文适配。
- `safety`：角色内容校验、敏感词、提示词安全规则。
- `admin`：后台接口聚合。
- `statistics`：统计查询。
- `common`：统一响应、异常处理、工具类。

## 16. 配置项建议

```yaml
app:
  auth:
    token-expire-seconds: 604800
  sms:
    code-expire-seconds: 300
    resend-interval-seconds: 60
    daily-send-limit: 10
    provider: mock
  bind:
    scene-expire-seconds: 300
    poll-interval-seconds: 2
  WECHAT_ILINK:
    callback-secret: ${WECHAT_ILINK_CALLBACK_SECRET}
    signature-expire-seconds: 300
  quota:
    default-total: 20
  role:
    custom-role-enabled: true
    public-role-review-required: true
    max-custom-role-count-per-user: 20
    max-character-config-length: 4000
```

## 17. 项目整体开发步骤

本项目建议按「先打通用户闭环，再完善后台和运营能力」的顺序开发。不要一开始同时铺开太多功能，优先保证用户能登录、选角色、绑定微信、在微信端按角色对话并扣减额度。

### 17.1 推荐开发顺序总览

1. 项目骨架和本地环境。
2. 数据库表结构和基础配置。
3. 用户手机号验证码登录，首次登录自动注册。
4. 管理员账号密码登录。
5. 平台角色展示和管理。
6. 用户自定义角色。
7. 额度账户。
8. 微信扫码绑定。
9. WECHAT_ILINK 角色上下文适配。
10. 对话成功扣减额度、异常不扣减。
11. 管理后台用户、额度、日志、统计。
12. 联调测试。
13. 部署上线。

### 17.2 第一步：项目骨架和环境准备

后端任务：

1. 创建 Spring Boot 后端项目。
2. 配置 Maven 或 Gradle 依赖。
3. 接入 MySQL。
4. 接入 Redis。
5. 配置多环境文件：`dev`、`test`、`prod`。
6. 编写统一响应结构。
7. 编写统一异常处理。
8. 编写基础日志配置。
9. 增加健康检查接口：`GET /api/health`。

用户端前端任务：

1. 创建 Vue 3 + Vite 项目。
2. 接入 Element Plus。
3. 接入 Pinia。
4. 接入 Vue Router。
5. 封装 Axios 请求工具。
6. 封装登录 token 存储和请求拦截器。

管理端前端任务：

1. 创建独立的管理端 Vue 3 项目。
2. 使用独立端口和独立域名代理，例如本地 `5174`、线上 `admin.example.com`。
3. 准备后台基础布局：侧边栏、顶部栏、内容区。

验收标准：

- 后端可以启动。
- MySQL 和 Redis 可以连接。
- 用户端可以启动并访问。
- 管理端路由可以访问。
- `GET /api/health` 返回正常。

### 17.3 第二步：数据库和基础工程能力

数据库任务：

1. 创建 `sys_user`。
2. 创建 `sms_code_log`。
3. 创建 `user_quota`。
4. 创建 `ai_role`。
5. 创建 `ai_role_version`。
6. 创建 `user_wechat_bind`。
7. 创建 `bind_log`。
8. 创建 `quota_deduct_log`。
9. 创建 `callback_log`。
10. 创建 `role_review_log`。
11. 创建 `quota_adjust_log`。

后端任务：

1. 配置数据库迁移工具，建议使用 Flyway 或 Liquibase。
2. 创建实体类、Mapper、Service、Controller 基础结构。
3. 创建分页请求和分页响应结构。
4. 创建当前登录用户上下文工具。
5. 创建管理员权限校验注解或拦截器。

验收标准：

- 所有基础表可以自动创建或通过 SQL 初始化。
- 项目启动后不会因为表缺失报错。
- 后端有清晰模块目录：`auth`、`role`、`bind`、`quota`、`WECHAT_ILINK`、`admin`、`common`。

### 17.4 第三步：用户手机号验证码登录

后端任务：

1. 实现手机号格式校验。
2. 实现 `POST /api/user/auth/sms-code`。
3. 生成 6 位短信验证码。
4. 将验证码写入 Redis：`sms:login:code:{phone}`。
5. 实现 60 秒发送限制：`sms:login:limit:minute:{phone}`。
6. 实现每日发送次数限制：`sms:login:limit:day:{phone}:{yyyyMMdd}`。
7. 开发环境实现 Mock 短信服务。
8. 生产环境预留短信服务商适配接口。
9. 记录 `sms_code_log`。
10. 实现 `POST /api/user/auth/login`。
11. 验证码正确时查询手机号是否存在。
12. 手机号不存在时自动创建 `sys_user`。
13. 首次注册时初始化 `user_quota`。
14. 登录成功后删除 Redis 验证码。
15. 返回 token、用户信息和额度信息。
16. 实现 `GET /api/user/auth/me`。
17. 实现 `POST /api/user/auth/logout`。

前端任务：

1. 创建手机号验证码登录页。
2. 实现发送验证码按钮倒计时。
3. 实现验证码登录。
4. 登录成功后保存 token。
5. 登录成功后跳转角色列表页。
6. 请求错误时展示明确提示。

验收标准：

- 新手机号首次登录会自动注册。
- 老手机号登录不会重复创建用户。
- 验证码 5 分钟后过期。
- 验证码登录成功后不可重复使用。
- 60 秒内不能重复发送验证码。
- 用户刷新页面后能通过 token 获取当前用户。

### 17.5 第四步：管理员登录和后台基础框架

后端任务：

1. 初始化管理员账号。
2. 实现 `POST /api/admin/auth/login`。
3. 管理员密码使用 BCrypt 哈希。
4. 管理员 token 和普通用户 token 可以共用机制，但必须区分角色。
5. 后台接口统一校验 `ADMIN` 权限。

前端任务：

1. 创建管理员登录页。
2. 创建后台首页布局。
3. 创建后台路由守卫。
4. 创建后台退出登录。

验收标准：

- 管理员可以账号密码登录。
- 普通用户不能访问 `/api/admin/**`。
- 未登录访问后台会跳转管理员登录页。

### 17.6 第五步：平台角色功能

后端任务：

1. 实现平台角色初始化 SQL。
2. 实现 `GET /api/user/roles`。
3. 实现 `GET /api/user/roles/{roleId}`。
4. 用户端只返回启用角色。
5. 用户端不返回完整系统提示词。
6. 实现管理端角色列表。
7. 实现管理端新增角色。
8. 实现管理端编辑角色。
9. 实现管理端启用 / 禁用角色。
10. 保存角色时生成 `ai_role_version` 版本快照。

前端任务：

1. 用户端实现角色列表页。
2. 用户端实现角色详情页。
3. 管理端实现角色管理页。
4. 管理端实现角色新增 / 编辑弹窗或页面。
5. 管理端实现启用 / 禁用操作。

验收标准：

- 用户端能浏览平台预置角色。
- 管理员能维护平台角色。
- 禁用角色不会出现在用户端列表。
- 角色修改后有版本记录。

### 17.7 第六步：用户自定义角色

后端任务：

1. 实现自定义角色字段校验。
2. 实现角色名称、简介、人设、说话风格长度限制。
3. 实现基础敏感词检查。
4. 实现系统提示词模板拼装。
5. 实现 `POST /api/user/roles/custom`。
6. 实现 `PUT /api/user/roles/custom/{roleId}`。
7. 实现 `DELETE /api/user/roles/custom/{roleId}`。
8. 实现 `POST /api/user/roles/custom/{roleId}/submit-review`。
9. 私有角色保存后直接可用。
10. 公开角色必须进入审核状态。
11. 已公开角色修改后重新进入审核。
12. 实现管理端角色审核接口。

前端任务：

1. 实现「我的角色」页面。
2. 实现创建角色页面。
3. 实现编辑角色页面。
4. 实现角色头像上传或头像 URL 输入。
5. 实现提交公开审核按钮。
6. 管理端实现角色审核页。
7. 管理端实现审核通过 / 驳回。

验收标准：

- 用户可以创建私有 AI 陪伴角色。
- 用户只能编辑自己的角色。
- 私有角色只有创建者可见。
- 公开角色审核通过后进入公共角色列表。
- 审核驳回的角色不会公开展示。

### 17.8 第七步：额度账户

后端任务：

1. 用户注册时自动创建额度账户。
2. 实现 `GET /api/user/quota`。
3. 实现管理员查看用户额度。
4. 实现管理员手动调整额度。
5. 写入 `quota_adjust_log`。
6. 额度调整要记录操作人、调整前、调整后和原因。

前端任务：

1. 用户端展示剩余额度。
2. 额度不足时给出明确提示。
3. 管理端用户列表展示额度。
4. 管理端实现额度调整弹窗。

验收标准：

- 新用户有默认额度。
- 用户能看到自己的剩余额度。
- 管理员能调整用户额度。
- 所有额度调整都有日志。

### 17.9 第八步：微信扫码绑定

后端任务：

1. 实现 `POST /api/user/bind/qrcode`。
2. 生成不可预测的 `scene_id`。
3. Redis 写入 `bind:scene:{scene_id}`，TTL 5 分钟。
4. Redis 写入 `bind:user:latest:{user_id}`，TTL 5 分钟。
5. 同一用户重新生成二维码时，旧二维码标记为作废。
6. 调用 WECHAT_ILINK 二维码接口，或开发期使用 Mock 二维码。
7. 实现 `GET /api/user/bind/status`。
8. 查询绑定状态时校验 `scene_id` 属于当前登录用户。
9. 实现 `POST /api/WECHAT_ILINK/callback/bind-success`。
10. 回调接口校验签名。
11. 回调接口校验 `eventId` 幂等。
12. 回调接口校验 `scene_id` 未过期、未使用。
13. 写入或更新 `user_wechat_bind`。
14. 写入 `bind_log`。
15. 更新 Redis 状态为 `BOUND`。

前端任务：

1. 在角色详情页增加绑定按钮。
2. 点击绑定后弹出二维码弹窗。
3. 二维码弹窗展示 5 分钟倒计时。
4. 前端每 2 秒轮询绑定状态。
5. 绑定成功后展示成功结果和剩余额度。
6. 二维码过期后停止轮询并提示重新生成。

验收标准：

- 每个用户每次绑定都有独立二维码。
- 二维码 5 分钟过期。
- 旧二维码不可继续绑定。
- WECHAT_ILINK 回调后网页能自动显示绑定成功。
- 重复绑定回调不会创建重复绑定关系。

### 17.10 第九步：WECHAT_ILINK 角色上下文适配

后端任务：

1. 实现 `POST /api/WECHAT_ILINK/context`。
2. 根据 `wechatOpenid` 查询有效绑定关系。
3. 查询绑定角色。
4. 查询用户额度。
5. 角色禁用时返回明确错误。
6. 微信用户未绑定时返回明确错误。
7. 额度不足时返回明确错误。
8. 正常情况下返回系统提示词和模型参数。
9. 记录必要的上下文请求日志。

WECHAT_ILINK 任务：

1. 对接上下文接口。
2. 微信用户发消息时先请求角色上下文。
3. 将系统提示词注入 AI 对话。
4. 根据额度不足、未绑定等错误码给用户回复引导文案。

验收标准：

- 已绑定微信用户能加载正确角色。
- 未绑定用户不会进入模型对话。
- 额度不足用户不会继续消耗模型资源。
- 禁用角色不能继续使用。

### 17.11 第十步：对话扣减和异常处理

后端任务：

1. 实现 `POST /api/WECHAT_ILINK/callback/conversation-completed`。
2. 校验 WECHAT_ILINK 签名。
3. 校验 `eventId` 幂等。
4. 查询微信绑定关系。
5. 查询用户额度账户。
6. 使用条件更新扣减额度，避免并发超扣。
7. 写入 `quota_deduct_log`。
8. 重复 `eventId` 回调直接返回成功，不重复扣减。
9. 实现 `POST /api/WECHAT_ILINK/callback/conversation-failed`。
10. 异常回调只记录日志，不扣减额度。
11. 写入 `callback_log`。

验收标准：

- 对话成功扣减 1 次额度。
- 对话失败不扣减额度。
- 重复完成回调不重复扣减。
- 并发回调不会扣成负数。
- 扣减日志可查询。

### 17.12 第十一步：管理后台完善

后端任务：

1. 实现用户列表查询。
2. 实现用户绑定关系查询。
3. 实现用户额度查询和调整。
4. 实现角色审核列表。
5. 实现绑定日志查询。
6. 实现额度扣减日志查询。
7. 实现 WECHAT_ILINK 回调日志查询。
8. 实现异常日志查询。
9. 实现统计概览。
10. 实现角色绑定量统计。
11. 实现额度消耗统计。
12. 实现用户活跃统计。

前端任务：

1. 实现后台仪表盘。
2. 实现角色管理页。
3. 实现角色审核页。
4. 实现用户管理页。
5. 实现额度调整弹窗。
6. 实现绑定日志页。
7. 实现扣减日志页。
8. 实现异常日志页。
9. 实现统计页面。

验收标准：

- 管理员能看到用户、角色、绑定、额度、日志。
- 管理员能审核用户公开角色。
- 管理员能调整额度并看到调整日志。
- 管理员能定位 WECHAT_ILINK 回调异常。

### 17.13 第十二步：Mock 联调

后端 Mock 任务：

1. 提供 Mock 短信验证码。
2. 提供 Mock WECHAT_ILINK 二维码返回。
3. 提供 Mock 绑定成功回调脚本。
4. 提供 Mock 对话完成回调脚本。
5. 提供 Mock 对话异常回调脚本。

联调任务：

1. 跑通手机号登录。
2. 跑通平台角色绑定。
3. 跑通自定义角色绑定。
4. 跑通绑定成功回调。
5. 跑通角色上下文获取。
6. 跑通成功扣减。
7. 跑通异常不扣减。
8. 跑通后台日志查询。

验收标准：

- 不依赖真实 WECHAT_ILINK 也能完整演示业务闭环。
- 前后端主要页面和接口全部可用。
- 关键异常场景都有明确错误提示。

### 17.14 第十三步：真实 WECHAT_ILINK 联调

准备工作：

1. 确认 WECHAT_ILINK 网关地址。
2. 确认二维码生成接口。
3. 确认绑定成功回调字段。
4. 确认对话完成回调字段。
5. 确认对话异常回调字段。
6. 配置回调签名密钥。
7. 配置公网可访问的后端回调地址。

联调顺序：

1. 真实生成二维码。
2. 微信 iLink Bot 扫码。
3. 后端收到绑定成功回调。
4. 网页轮询展示绑定成功。
5. 微信发送消息。
6. WECHAT_ILINK 请求角色上下文。
7. WECHAT_ILINK 加载角色人设并完成回复。
8. WECHAT_ILINK 回调对话完成。
9. 后端扣减额度。
10. 网页和后台能看到最新额度和日志。

验收标准：

- 真实微信扫码绑定成功。
- 真实微信对话能加载正确角色。
- 真实对话完成后额度正确扣减。
- WECHAT_ILINK 重试回调不会导致重复扣减。

### 17.15 第十四步：测试和修复

功能测试：

1. 手机号验证码登录。
2. 首次登录注册。
3. 平台角色展示。
4. 自定义角色创建。
5. 自定义角色审核。
6. 二维码绑定。
7. WECHAT_ILINK 对话。
8. 额度扣减。
9. 管理后台。

异常测试：

1. 验证码错误。
2. 验证码过期。
3. 短信频繁发送。
4. 二维码过期。
5. 旧二维码扫码。
6. 重复绑定回调。
7. 重复扣减回调。
8. 额度不足。
9. 角色禁用。
10. WECHAT_ILINK 签名错误。

并发测试：

1. 同一用户并发生成二维码。
2. 同一 `eventId` 并发扣减。
3. 同一用户余额只剩 1 次时并发扣减。

验收标准：

- 所有核心流程通过测试。
- 所有幂等场景通过测试。
- 额度不会出现负数。
- 异常日志可追踪。

### 17.16 第十五步：部署上线

后端部署任务：

1. 准备生产 MySQL。
2. 准备生产 Redis。
3. 配置生产环境变量。
4. 配置短信服务商密钥。
5. 配置 WECHAT_ILINK 回调密钥。
6. 配置文件上传或对象存储。
7. 配置日志路径和日志轮转。
8. 构建后端 Jar 包。
9. 配置服务启动脚本。

前端部署任务：

1. 配置生产 API 地址。
2. 构建用户端前端。
3. 构建管理端前端。
4. 部署静态资源到 Nginx。
5. 配置前端路由回退。
6. 配置 HTTPS。

上线检查：

1. 管理员账号可登录。
2. 手机号验证码可发送。
3. 用户可首次登录注册。
4. 平台角色可展示。
5. 自定义角色可创建。
6. 二维码可生成。
7. 微信扫码可绑定。
8. 微信对话可加载角色。
9. 成功对话可扣减额度。
10. 异常对话不扣减。
11. 后台日志可查询。

验收标准：

- 生产环境完整业务闭环可用。
- 敏感配置没有写死在代码中。
- 出现异常时可以通过日志定位。
- 有明确回滚方案。

### 17.17 建议的第一版 MVP 范围

第一版优先做：

1. 手机号验证码登录。
2. 平台角色列表和详情。
3. 用户自定义私有角色。
4. 生成二维码并绑定微信。
5. 微信端按绑定角色对话。
6. 对话成功扣减额度。
7. 管理员角色管理。
8. 管理员用户额度管理。
9. 基础日志查询。

第一版暂缓做：

1. 角色广场复杂推荐。
2. 角色点赞、收藏、评论。
3. 长期记忆和向量库。
4. 付费订单系统。
5. 多 WECHAT_ILINK 网关部署。
6. 网页聊天。
7. 复杂 RBAC 权限系统。

## 18. 测试重点

- 手机号验证码 5 分钟过期。
- 同一手机号 60 秒内不可重复发送验证码。
- 新手机号首次登录自动注册并初始化额度。
- 老手机号重复登录不重复创建用户。
- 验证码登录成功后不可重复使用。
- 二维码 5 分钟过期。
- 同一用户多次生成二维码，旧二维码不可绑定。
- 同一 `scene_id` 重复回调不重复绑定。
- 同一扣减 `eventId` 重复回调不重复扣减。
- 并发扣减不出现负数额度。
- 对话异常不扣减。
- 角色禁用后新绑定不可生成，已绑定用户对话策略需明确，建议禁止继续使用禁用角色。
- 未绑定微信用户请求角色上下文时返回明确未绑定状态。
- 额度不足时不调用模型或不允许继续对话。
- 管理员接口普通用户不可访问。

## 19. 待确认问题

- 短信服务商选择：阿里云短信、腾讯云短信、华为云短信，还是其他服务商。
- 是否需要图形验证码或滑块验证码来保护短信发送接口。
- 额度商业模式：免费额度、充值购买，还是后台人工调整。
- 一个网站用户是否允许绑定多个微信账号。
- 一个微信用户是否允许切换多个角色，还是始终只保留一个当前有效角色。
- 角色禁用后，已绑定用户是否立即不可用。
- WECHAT_ILINK 生成二维码的具体接口形态和事件字段，以实际网关文档为准。
- 模型供应商和模型名称是否固定，还是每个角色可独立配置。
- 用户自定义角色是否允许公开分享给其他用户使用。
- 公开角色是否需要人工审核，还是先机器审核后人工抽检。
- 用户是否需要长期记忆能力，例如昵称、偏好、重要事件。
- 陪伴类对话是否需要危机干预提示和安全兜底话术。

## 20. 补充建议

- AI 陪伴产品建议优先打磨角色创建和绑定闭环，不要过早做复杂社区功能。
- 自定义角色建议用结构化字段生成提示词，而不是让普通用户直接填写完整 Prompt。
- 陪伴场景要保留安全边界，例如医疗、法律、金融建议，以及极端情绪场景的兜底回复。
- 可以先做「私有自定义角色」，公开分享和角色市场放到第二阶段。
- 如果后续做长期陪伴，建议增加用户偏好、角色记忆、重要事件摘要，但 MVP 先不要引入向量库。
- 后端先实现 Mock WECHAT_ILINK 回调接口，方便前端和后端独立联调。
- 管理后台保留回调日志原文，方便排查对接问题。
- 额度扣减日志和回调日志保留 `eventId`，后续问题追踪会更方便。
- 前端绑定弹窗中展示倒计时，过期后自动停止轮询。
- 角色系统提示词建议支持版本号，后续可以追踪用户对话时使用的是哪一版角色配置。
- 如果后续支持付费，建议新增 `quota_order` 和 `quota_adjust_log`，不要只依赖 `user_quota` 当前值。

