# 云羲 AI Code Wiki

> 本文档基于源码自动梳理，覆盖项目整体架构、前后端模块职责、关键类与函数、数据模型、依赖关系、配置、安全机制与运行方式。
> 技术栈：Spring Boot 2.7.18 + JDK 1.8 + MySQL + JdbcTemplate（后端） + Vue 3 + TypeScript + Vite（前端，用户端 + 管理端）。

---

## 目录

- [1. 项目概述](#1-项目概述)
- [2. 整体架构](#2-整体架构)
- [3. 后端模块职责](#3-后端模块职责)
- [4. 后端关键类与函数](#4-后端关键类与函数)
- [5. 前端用户端（frontend）](#5-前端用户端frontend)
- [6. 前端管理端（frontend-admin）](#6-前端管理端frontend-admin)
- [7. 数据模型](#7-数据模型)
- [8. 依赖关系](#8-依赖关系)
- [9. 配置说明](#9-配置说明)
- [10. 安全机制](#10-安全机制)
- [11. 运行方式](#11-运行方式)
- [12. 设计要点与注意事项](#12-设计要点与注意事项)
- [附录：关键路径速查](#附录关键路径速查)

---

## 1. 项目概述

**项目名称**：yunxi-ai（云羲 AI）

**定位**：面向 C 端用户的 AI 内容生成 SaaS 平台，提供文章改写、链接改写、文案改写、多文融合、小红书/头条/公众号创作、AI 女友/男友聊天等工具，配套用户认证、会员套餐、代理分销、支付、管理后台。

**仓库结构**：

```
yunxi_ai/
├── backend/              Spring Boot 后端（端口 8080）
├── frontend/             Vue 3 用户端（端口 5173，移动端优先）
├── frontend-admin/       Vue 3 + Element Plus 管理端（端口 5174）
├── database/             数据库 schema 与种子数据
├── deploy-package/       部署打包（jar + dist + sql + 文档）
└── docs/                 项目文档
```

**技术选型**：

| 维度 | 选型 | 说明 |
|------|------|------|
| 后端框架 | Spring Boot 2.7.18 | 单体应用 |
| 后端 JDK | 1.8 | |
| 数据库 | MySQL 5.5.62+ | 驱动 5.1.49 |
| 数据访问 | JdbcTemplate | 手写 SQL，无 ORM |
| 缓存 | 无 Redis | Token 用 DB + 内存双轨，部分配置 60s 内存缓存 |
| 后端安全 | spring-security-crypto | 仅用 BCrypt，未引入 Spring Security |
| AI 接入 | 自实现 OpenAI 兼容 HTTP 客户端 | 支持 DeepSeek/豆包/小米 MiMo |
| 短信 | 阿里云 DYPNS + dysms | 手写签名，未引入官方 SDK |
| 支付 | alipay-sdk-java + 自实现微信 H5 | 支付宝 RSA2 签名 |
| 邮件 | spring-boot-starter-mail | |
| 数据库迁移 | 手写 `@PostConstruct` | 启动自动建表+插默认数据，无 Flyway/Liquibase |
| 前端框架 | Vue 3.5 + TypeScript 5.7 + Vite 6.0 | 用户端与管理端共用 |
| 前端状态 | Pinia | |
| 前端路由 | Vue Router 4 | createWebHistory 模式 |
| 前端 HTTP | axios 1.7+ | 统一封装拦截器 |
| 用户端 UI | 全手写 + CSS 变量 | 无 UI 组件库，移动端优先 |
| 管理端 UI | Element Plus 2.11 | |
| 用户端 Markdown | marked + dompurify + highlight.js | + remar-stream（React 组件，流式渲染） |
| 部署代理 | Vite proxy `/api` `/uploads` → 8080 | 开发期跨域解决 |

**启动入口**：
- 后端：[YunxiAiApplication.java](backend/src/main/java/com/yunxi/ai/YunxiAiApplication.java)
- 用户端：[frontend/src/main.ts](frontend/src/main.ts)
- 管理端：[frontend-admin/src/main.ts](frontend-admin/src/main.ts)

---

## 2. 整体架构

### 2.1 全栈架构

```
┌──────────────────────────────────────────────────────────────┐
│  浏览器                                                        │
│  ├─ 用户端 frontend:5173    管理端 frontend-admin:5174         │
│  └─ Vite proxy /api /uploads → backend:8080                   │
└────────────────────────────┬─────────────────────────────────┘
                             ↓ HTTP /api/*
┌──────────────────────────────────────────────────────────────┐
│  Spring Boot 后端 backend:8080                                 │
│  ├─ AuthInterceptor / AdminAuthInterceptor（双拦截器链）       │
│  ├─ Controller → Service → Repository(JdbcTemplate) → MySQL   │
│  ├─ GlobalExceptionHandler 统一异常→ApiResult                  │
│  ├─ DatabaseMigration 启动自动迁移                             │
│  └─ 外部集成：DeepSeek/豆包/小米、阿里云短信、支付宝、邮件      │
└──────────────────────────────────────────────────────────────┘
```

### 2.2 后端分层架构

```
Controller 层（@RestController，统一返回 ApiResult<T>，@Valid 校验）
    ↓
Service 层（@Service，抛 BusinessException(ErrorCode) 表达业务错误）
    ↓
Repository 层（@Repository + JdbcTemplate，手写 SQL，RowMapper 映射）
    ↓
MySQL (yunxi_ai)
```

**横向切面**：
- `GlobalExceptionHandler` 统一异常→`ApiResult`
- `AuthInterceptor` / `AdminAuthInterceptor` 双拦截器链
- `CurrentUser`（ThreadLocal）持有登录用户上下文
- `DatabaseMigration` 启动时自动迁移

### 2.3 后端包结构

```
com.yunxi.ai
├── YunxiAiApplication              启动类
├── common                          通用基础设施
│   ├── api                         ApiResult / ErrorCode
│   ├── config                      DatabaseMigration / SecurityBeanConfig / WebMvcConfig
│   ├── exception                   BusinessException / GlobalExceptionHandler
│   └── security                    AuthInterceptor / CurrentUser / UserSession / AuthTokenResolver
└── module                          业务模块（按域划分）
    ├── admin / auth / ai / generation / user / system / payment / member / health
```

### 2.4 前端通用结构（用户端与管理端一致）

```
src/
├── main.ts                入口（createApp + Pinia + Router [+ ElementPlus]）
├── App.vue                根组件（仅 RouterView）
├── router/index.ts        路由表 + 路由守卫
├── layouts/               布局组件（MobileLayout / AdminLayout）
├── stores/                Pinia 状态（auth / appCache / toolCache）
├── api/                   axios 封装 + 各模块 API 函数
│   └── http.ts            baseURL + 请求/响应拦截器
├── utils/                 工具函数
└── views/                 页面组件（懒加载）
```

---

## 3. 后端模块职责

### 3.1 common 包（通用基础设施）

| 子包 | 文件 | 职责 |
|------|------|------|
| `common/api` | [ApiResult.java](backend/src/main/java/com/yunxi/ai/common/api/ApiResult.java) | 统一响应 `{code, message, data, timestamp}` |
| | [ErrorCode.java](backend/src/main/java/com/yunxi/ai/common/api/ErrorCode.java) | 错误码枚举 |
| `common/exception` | [BusinessException.java](backend/src/main/java/com/yunxi/ai/common/exception/BusinessException.java) | 携 code 的业务异常 |
| | [GlobalExceptionHandler.java](backend/src/main/java/com/yunxi/ai/common/exception/GlobalExceptionHandler.java) | `@RestControllerAdvice` 统一兜底 |
| `common/config` | [DatabaseMigration.java](backend/src/main/java/com/yunxi/ai/common/config/DatabaseMigration.java) | 启动自动建表+迁移+默认数据 |
| | [SecurityBeanConfig.java](backend/src/main/java/com/yunxi/ai/common/config/SecurityBeanConfig.java) | 注册 `BCryptPasswordEncoder` |
| | [WebMvcConfig.java](backend/src/main/java/com/yunxi/ai/common/config/WebMvcConfig.java) | 注册拦截器 + 静态资源映射 |
| `common/security` | [AuthInterceptor.java](backend/src/main/java/com/yunxi/ai/common/security/AuthInterceptor.java) | 用户端登录拦截 |
| | [AuthTokenResolver.java](backend/src/main/java/com/yunxi/ai/common/security/AuthTokenResolver.java) | 解析 `Bearer xxx` |
| | [CurrentUser.java](backend/src/main/java/com/yunxi/ai/common/security/CurrentUser.java) | ThreadLocal 用户上下文 |
| | [UserSession.java](backend/src/main/java/com/yunxi/ai/common/security/UserSession.java) | 不可变 (userId, token) |

### 3.2 module 包（业务模块）

| 模块 | 路径前缀 | 职责 |
|------|----------|------|
| `admin` | `/api/admin/**` | 后台管理：管理员登录、仪表盘、用户/代理/工具/分类/模型/供应商/会员套餐/生成记录 CRUD、模型连通性测试、文件上传 |
| `auth` | `/api/auth/**` | 用户认证：图形验证码、RSA 公钥、用户名/邮箱/手机号注册与登录、邮箱/短信验证码、密码重置、登出 |
| `ai` | `/api/ai/**`、`/api/templates/**` | AI 工具展示：首页工具、工具详情、模板分组、模板详情（只读） |
| `generation` | `/api/ai/generate*`、`/api/history/**` | AI 内容生成核心：同步生成、SSE 流式生成、文章抓取、历史记录 |
| `user` | `/api/user/**` | 用户中心：资料、代理邀请/收益/粉丝/客户、密码/昵称/头像、邮箱/手机号绑定、支付宝账号、提现 |
| `system` | `/api/**`（公开）+ `/api/admin/**`（管理） | 系统配置：内容页、客服、邮件、短信、公告、教程、文章渠道、反馈、UI 图标、邮件模板 |
| `payment` | `/api/payment/**` + `/api/admin/payment/**` | 支付：微信 H5、支付宝 H5、订单同步、退款、提现管理 |
| `member` | `/api/member/**` | 会员套餐与代理套餐展示 |
| `health` | `/api/health`、`/api/dev/**` | 健康检查 + 开发环境异常测试（`@Profile("dev")`） |

---

## 4. 后端关键类与函数

### 4.1 admin 模块（后台管理）

**[AdminController.java](backend/src/main/java/com/yunxi/ai/module/admin/AdminController.java)** — `@RequestMapping("/api/admin")`，约 50 个端点，按域分组：

| 域 | 端点示例 |
|----|---------|
| 管理员认证 | `POST /auth/login`、`GET/PUT /auth/profile` |
| 仪表盘 | `GET /dashboard/stats` |
| 用户管理 | `GET/POST /users`、`PUT/DELETE /users/{id}`、`PATCH /users/{id}/status`、`POST /users/batch-delete` |
| 代理管理 | `GET /agents`、`PUT /agents/{id}`、`POST /agents/{id}/rewards`、`POST /agents/rewards`、`GET/PUT /agents/reward-config` |
| 工具管理 | `GET/POST /tools`、`PUT/DELETE /tools/{id}`、`PATCH /tools/{id}/enabled` |
| 工具分类 | `GET/POST /tool-categories`、`PUT/DELETE /tool-categories/{id}`、`PATCH .../enabled`、`PATCH .../model` |
| 模型/供应商 | `GET/POST /models`、`PUT/DELETE /models/{id}`、`POST /models/test`、`PATCH /models/{id}/enabled`、`GET/POST /providers`、`PUT/DELETE /providers/{id}` |
| 会员套餐 | `GET/POST /members/packages`、`PUT /members/packages/{id}`、`PATCH .../enabled`、`POST .../batch-delete` |
| 免费试用 | `GET/PUT /members/free-trial` |
| 生成记录 | `GET /generations`、`POST /generations/batch-delete` |

**[AdminService.java](backend/src/main/java/com/yunxi/ai/module/admin/AdminService.java)** — 核心常量与方法：

- 常量：`TOKEN_TTL_MILLIS = 12h`、`CODE_PATTERN = ^[A-Z0-9_]{2,50}$`、`USERNAME_PATTERN = ^[A-Za-z0-9_]{4,20}$`、`HOME_CORE_CATEGORY = "HOME_CORE"`（禁止删除）
- `login(AdminLoginRequest)`：查 `admin_account` 表 → BCrypt 比对 → 生成 UUID token → 存 `adminTokenStore`
- `testModel(...)`：构造 `AiModel` 调 `routingAiProvider.chat` 实测连通性，prompt 为 `"请回复\"OK\"，不要输出其他内容。"`
- `updateFreeTrialGenerateCount(...)`：更新免费试用次数后同步给所有非会员用户
- `createAgentRewards(...)`：批量给活跃代理发奖励，订单号 `JL + yyyyMMddHHmmss + 8位UUID`
- `normalizeUser(...)`：处理会员/代理身份互斥、套餐有效期、代理套餐赠送会员天数

**Token 存储**：
- [AdminTokenStore.java](backend/src/main/java/com/yunxi/ai/module/admin/AdminTokenStore.java)（接口）
- [InMemoryAdminTokenStore.java](backend/src/main/java/com/yunxi/ai/module/admin/InMemoryAdminTokenStore.java) — **真内存** `ConcurrentHashMap<String, TokenValue>`，TTL 12h，惰性过期删除

**实体/配置**：
- [AdminAccount.java](backend/src/main/java/com/yunxi/ai/module/admin/AdminAccount.java) — POJO：`id / username / passwordHash`
- [AdminSession.java](backend/src/main/java/com/yunxi/ai/module/admin/AdminSession.java) — 不可变：`username / token`
- [AdminProperties.java](backend/src/main/java/com/yunxi/ai/module/admin/AdminProperties.java) — `@ConfigurationProperties("yunxi.admin")`，默认 `admin / Admin@123`
- [AdminAuthInterceptor.java](backend/src/main/java/com/yunxi/ai/module/admin/AdminAuthInterceptor.java) — 拦截 `/api/admin/**`（排除 `/api/admin/auth/login`），**不写 CurrentUser**

### 4.2 auth 模块（用户认证）

**[AuthController.java](backend/src/main/java/com/yunxi/ai/module/auth/AuthController.java)** — `@RequestMapping("/api/auth")`，14 个端点：

| 方法 | 路径 | 作用 |
|------|------|------|
| GET | `/captcha` | 图形验证码（captchaId + base64 PNG） |
| GET | `/password-public-key` | RSA 公钥（base64） |
| POST | `/register` | 用户名注册 |
| POST | `/email/register-code` | 邮箱注册验证码 |
| POST | `/email/reset-password-code` | 邮箱找回密码验证码（需 captcha） |
| POST | `/sms/login-code` | 短信登录验证码（需 captcha） |
| POST | `/sms/register-code` | 短信注册验证码 |
| POST | `/sms/reset-password-code` | 短信找回密码验证码（需 captcha） |
| POST | `/reset-password` | 邮箱重置密码 |
| POST | `/mobile/reset-password` | 手机号重置密码 |
| POST | `/email/register` | 邮箱注册 |
| POST | `/login` | 邮箱/手机号 + 密码登录（自动识别） |
| POST | `/mobile/login` | 手机号 + 短信验证码登录 |
| POST | `/mobile/register` | 手机号 + 短信验证码注册 |
| GET | `/account-status` | 账号是否已注册 |
| POST | `/logout` | 登出 |

**[AuthService.java](backend/src/main/java/com/yunxi/ai/module/auth/AuthService.java)** — 关键常量与方法：

- 常量：`USERNAME_PATTERN = ^[A-Za-z0-9_]{4,20}$`、`TOKEN_TTL_MILLIS = 7 天`
- `login(LoginRequest)`：自适应登录，根据 account 是否含 `@` 判断邮箱、是否匹配 `^1[3-9]\d{9}$` 判断手机号。**邮箱登录仅当用户存在时才校验图形验证码**（防探测账号），手机号登录强制校验
- `register / emailRegister / mobileRegister`：三种注册，后两者自动生成用户名并 `bindInvite` 绑定邀请人
- `buildAuthResponse`：token = `UUID.randomUUID()` 去横线（32 位 hex），存 `authTokenStore`
- `validatePassword`：密码长度 **8-16 位**（注意与管理员 8-32 位不同）

**[CaptchaService.java](backend/src/main/java/com/yunxi/ai/module/auth/CaptchaService.java)** — 纯 JDK 实现：
- 字符集 `ABCDEFGHJKLMNPQRSTUVWXYZ23456789`（去除易混淆 `0/O/1/I/L`）
- 120×40 图片，4 位验证码，TTL 5 分钟，`SecureRandom`
- `renderBase64`：`BufferedImage` + `Graphics2D` 手绘，16 条干扰线

**[SmsVerificationService.java](backend/src/main/java/com/yunxi/ai/module/auth/SmsVerificationService.java)** — 短信验证码：
- 五场景：`LOGIN / CHANGE_MOBILE / RESET_PASSWORD / BIND_MOBILE / VERIFY_BOUND_MOBILE`
- 手机号正则 `^1[3-9]\d{9}$`，发送间隔 60 秒
- **验证码 BCrypt 哈希入库**，不存明文
- 支持供应商：`ALIYUN / ALIYUN_SMS / DYSMS`（普通短信）与 `ALIYUN_DYPNS / DYPNS`（DYPNS，默认）

**[EmailVerificationService.java](backend/src/main/java/com/yunxi/ai/module/auth/EmailVerificationService.java)** — 邮件验证码：
- 四场景：`REGISTER / BIND_EMAIL / UNBIND_EMAIL / RESET_PASSWORD`
- 60 秒发送间隔，BCrypt 哈希入库
- 模板渲染：`{{key}}` 占位符替换；无模板时回退到内置 Google 风格 HTML

**[AliyunDypnsClient.java](backend/src/main/java/com/yunxi/ai/module/auth/AliyunDypnsClient.java)** — **手写签名，未引入官方 SDK**：
- DYPNS 端点 `https://dypnsapi.aliyuncs.com/`，Action `SendSmsVerifyCode`，`ReturnVerifyCode=true`（阿里云生成验证码）
- 普通短信端点 `https://dysmsapi.aliyuncs.com/`，Action `SendSms`（本地生成 6 位数字）
- 签名：阿里云 RPC v1.0，`HMAC-SHA1` + Base64，key = `accessKeySecret + "&"`

**[PasswordCryptoService.java](backend/src/main/java/com/yunxi/ai/module/auth/PasswordCryptoService.java)** — 传输层加密：
- `@PostConstruct init()`：每次启动生成 2048 位 RSA 密钥对，**不持久化**
- 算法：`RSA/ECB/OAEPWithSHA-256AndMGF1Padding`
- 密文前缀 `rsa:v1:`，`decryptIfEncrypted` 仅解密此前缀，否则原样返回（兼容旧客户端）

**Token 存储**：
- [AuthTokenStore.java](backend/src/main/java/com/yunxi/ai/module/auth/store/AuthTokenStore.java)（接口）
- [InMemoryAuthTokenStore.java](backend/src/main/java/com/yunxi/ai/module/auth/store/InMemoryAuthTokenStore.java) — **命名误导，实际是 DB 存储**，操作 `auth_token` 表

**[CaptchaStore.java](backend/src/main/java/com/yunxi/ai/module/auth/store/CaptchaStore.java) / [InMemoryCaptchaStore.java](backend/src/main/java/com/yunxi/ai/module/auth/store/InMemoryCaptchaStore.java)** — 真内存 `ConcurrentHashMap`，大小写不敏感，一次性消费。

### 4.3 ai 模块（AI 工具展示，只读）

**[AiToolController.java](backend/src/main/java/com/yunxi/ai/module/ai/AiToolController.java)** — `@RequestMapping("/api")`，4 个 GET 端点：

| 方法 | 路径 | 作用 |
|------|------|------|
| GET | `/ai/tools` | 首页核心工具列表（`category=HOME_CORE`） |
| GET | `/ai/tools/{toolCode}` | 工具详情（含 `inputSchema`） |
| GET | `/templates/groups?keyword=` | 模板分类分组（排除 HOME_CORE，支持关键词模糊搜索） |
| GET | `/templates/{toolCode}` | 模板详情 |

> **注意**：此 Controller 仅提供只读查询，工具/分类/模型的增删改在 [AdminController.java](backend/src/main/java/com/yunxi/ai/module/admin/AdminController.java)。

**Repository**：
- [AiToolRepository.java](backend/src/main/java/com/yunxi/ai/module/ai/AiToolRepository.java) — `findHomeTools / findEnabledByCode / findTemplateCategories / findTemplateTools(keyword)`
- [AiModelRepository.java](backend/src/main/java/com/yunxi/ai/module/ai/AiModelRepository.java) — `findEnabledByCode / findById / findFirstEnabled`

### 4.4 generation 模块（AI 内容生成核心）

**[AiGenerateController.java](backend/src/main/java/com/yunxi/ai/module/generation/AiGenerateController.java)** — `@RequestMapping("/api/ai")`：

| 方法 | 路径 | 响应 | 作用 |
|------|------|------|------|
| POST | `/generate` | `ApiResult<GenerateResponse>` | 同步生成 |
| POST | `/generate/stream` | `text/event-stream` | SSE 流式生成 |

`generateStream` 设置 `Cache-Control: no-cache`、`Connection: keep-alive`、`X-Accel-Buffering: no`（禁用 Nginx 缓冲）。

**[AiGenerateService.java](backend/src/main/java/com/yunxi/ai/module/generation/AiGenerateService.java)** — 生成核心：

- `generate(GenerateRequest)`：同步，`aiProvider.chat` 一次性返回
- `generateStream(GenerateRequest)`：流式，创建 `SseEmitter(180_000L)`（180s 超时），先发 `record` 事件推 `recordId`，再启守护线程 `ai-generate-stream-{recordId}` 异步调用 `aiProvider.streamChat`，分块批量推送，最后发 `done`
- `StreamChunkBuffer`：满 24 字符 / 遇 `\n\n` / 距上次 flush ≥80ms 任一满足才发 `chunk` 事件

**`prepareGenerate` 编排流程**：
1. `CurrentUser.getUserId()` 校验用户状态/会员/次数
2. `aiToolRepository.findEnabledByCode(toolCode)` 取工具
3. `validateInput`：按 `tool.inputSchema` 校验必填与数字类型
4. `enrichLinkRewriteInput`：仅对 `LINK_REWRITE` / `LINK_FUSION` 工具，正则提取 URL → `ArticleContentFetcher.fetch` → 注入 `articleUrl/articleTitle/articleContent`
5. `PromptRenderer.render`：`{field}` 占位符替换
6. 附加段落：`appendFetchedArticlePrompt` / `appendLengthPrompt` / `appendMarkdownFormatRequirement`（非聊天工具追加 9 条 Markdown 约束）/ `appendHumanizedCreationRequirement`（去 AI 味）/ `appendRoleChatTimeContext`（仅聊天工具追加 `Asia/Shanghai` 时间与中文星期）
7. `resolveModel`：`tool.modelCode` → `yunxi.ai.default-model-code` → `findFirstEnabled()`，三级回退
8. `createPending`（普通工具）或 `createOrReplacePending`（聊天工具，同 tool_code 只保留 1 条）

**状态流转**：成功 `markSuccess(recordId, content, tokenUsage, modelName)`；失败 `markFailed(recordId, errorMessage)`；仅非会员调 `userRepository.consumeGenerateCount(userId)` 扣次数。

**`SINGLE_RECORD_CHAT_TOOLS`** = `{AI_GIRLFRIEND, AI_BOYFRIEND}`。

**[ArticleContentFetcher.java](backend/src/main/java/com/yunxi/ai/module/generation/ArticleContentFetcher.java)** — 文章抓取：
- URL 来源：遍历 `input` 的所有 value，正则 `https?://[^\s，。；、]+` 匹配第一个 URL
- 两级策略：
  1. **HTTP 直连**：`HttpURLConnection`，8s/12s 超时，UA 伪装 Chrome 124，HTML 上限 2MB
  2. **无头浏览器渲染**：正文为空/过短(<80字符)/命中反爬特征时触发，查找 Chrome/Edge（仅 Windows 4 个固定路径），`--headless=new --dump-dom --virtual-time-budget=12000`，20s 超时
- 解析：纯正则无 HTML 库，优先 `<article>` → 今日头条 JSON `content` → `article-content` 类 div → `<main>` → `<body>`
- 反爬识别：`byted_acrawler` / `__ac_signature` / `window.location.reload` / `error magic number`
- 正文截断上限 12000 字符

**Provider 体系**：
- [AiProvider.java](backend/src/main/java/com/yunxi/ai/module/generation/provider/AiProvider.java)（接口）— 仅声明 `chat`
- [RoutingAiProvider.java](backend/src/main/java/com/yunxi/ai/module/generation/provider/RoutingAiProvider.java) — `provider == "MOCK"` → `MockAiProvider`，否则 → `DeepSeekClient`（**非 implements AiProvider**，独立 `@Component` 提供 `chat` + `streamChat`）
- [DeepSeekClient.java](backend/src/main/java/com/yunxi/ai/module/generation/provider/DeepSeekClient.java) — **命名误导，实际是 OpenAI 兼容通用客户端**，支持 DeepSeek/豆包/小米 MiMo/任意 baseUrl
  - 默认 baseUrl 按 provider：`DEEPSEEK`→`https://api.deepseek.com`、`DOUBAO`→`https://ark.cn-beijing.volces.com/api/v3`、`XIAOMI`→`https://api.xiaomimimo.com/v1`
  - apiKey 优先级：`model.apiKey` → `System.getenv(model.apiKeyEnv)` → DeepSeek 默认配置
  - 流式按行读 `data:` 前缀，遇 `[DONE]` 结束
- [MockAiProvider.java](backend/src/main/java/com/yunxi/ai/module/generation/provider/MockAiProvider.java) — `implements AiProvider`，额外提供 `streamChat`

**[HistoryController.java](backend/src/main/java/com/yunxi/ai/module/generation/HistoryController.java)** — `@RequestMapping("/api/history")`：`GET /` 分页、`GET /{id}` 详情、`DELETE /{id}` 删除（仅自己的记录）

**[GenerationRecordRepository.java](backend/src/main/java/com/yunxi/ai/module/generation/GenerationRecordRepository.java)**：
- `createPending` / `createOrReplacePending`（聊天工具专用，UPDATE 覆盖 + DELETE 其余）
- `markSuccess` / `markFailed`
- `countByUserId` / `findPageByUserId` / `findByIdAndUserId` / `deleteByIdAndUserId`
- 常量 `CHAT_TOOL_MATCH`（识别 AI 女友/男友）、`CHAT_HISTORY_FILTER`（聊天工具只保留每个 user+tool 最新一条）

### 4.5 user / system / payment / member / health 模块

- **user**：[UserController.java](backend/src/main/java/com/yunxi/ai/module/user/UserController.java) — `/api/user/**`，profile/center、代理邀请/收益/粉丝/客户、密码/昵称/头像、邮箱/手机号绑定、支付宝账号、提现。`saveAvatarImage` 320×320 裁剪，0.82 JPEG 质量；`AGENT_READ_CACHE_TTL_MS = 10s`
- **system**：[SystemConfigController.java](backend/src/main/java/com/yunxi/ai/module/system/SystemConfigController.java)（公开）+ [AdminSystemConfigController.java](backend/src/main/java/com/yunxi/ai/module/system/AdminSystemConfigController.java)（管理）— content/support/settings/mail/settings/sms/announcements/tutorials/article-channels/feedback/ui-icons。`uiIconConfig()` 60s TTL 缓存
- **payment**：[PaymentController.java](backend/src/main/java/com/yunxi/ai/module/payment/PaymentController.java) + [AdminPaymentController.java](backend/src/main/java/com/yunxi/ai/module/payment/AdminPaymentController.java) — 微信 H5、支付宝 H5、订单同步、退款、提现管理。[PaymentService.java](backend/src/main/java/com/yunxi/ai/module/payment/PaymentService.java) 集成 `AlipayClient`（RSA2 签名），`@Transactional` 订单状态同步 + 权益发放
- **member**：[MemberPackageController.java](backend/src/main/java/com/yunxi/ai/module/member/MemberPackageController.java) — `GET /api/member/packages`（MEMBER）、`GET /api/member/agent-packages`（AGENT）
- **health**：[HealthController.java](backend/src/main/java/com/yunxi/ai/module/health/HealthController.java) — `GET /api/health`；[DevExceptionController.java](backend/src/main/java/com/yunxi/ai/module/health/DevExceptionController.java) — `@Profile("dev")`，`/api/dev/business-error`、`/api/dev/validation-error`

### 4.6 common 包通用组件

**[ApiResult.java](backend/src/main/java/com/yunxi/ai/common/api/ApiResult.java)** — 泛型四字段 `{code, message, data, timestamp}`，`ok(data)` 返回 code=0，`fail(code, msg)` 返回错误。

**[ErrorCode.java](backend/src/main/java/com/yunxi/ai/common/api/ErrorCode.java)** — 错误码枚举：

| 类别 | 枚举 | code | message |
|------|------|------|---------|
| HTTP 通用 | `BAD_REQUEST` | 400 | 请求参数错误 |
| | `UNAUTHORIZED` | 401 | 请先登录 |
| | `FORBIDDEN` | 403 | 没有权限访问 |
| | `NOT_FOUND` | 404 | 资源不存在 |
| | `TOO_MANY_REQUESTS` | 429 | 请求过于频繁 |
| | `INTERNAL_ERROR` | 500 | 系统繁忙，请稍后再试 |
| 用户类 | `USER_NOT_FOUND` | 10001 | 用户不存在 |
| | `USER_DISABLED` | 10002 | 账号已被禁用 |
| | `USERNAME_EXISTS` | 10003 | 用户名已存在 |
| | `PASSWORD_ERROR` | 10004 | 用户名或密码错误 |
| | `CAPTCHA_ERROR` | 10005 | 图形验证码错误或已过期 |
| AI 类 | `AI_TOOL_NOT_FOUND` | 20001 | AI 工具不存在 |
| | `AI_GENERATE_FAILED` | 20002 | AI 生成失败 |
| | `GENERATE_COUNT_NOT_ENOUGH` | 20003 | 剩余生成次数不足 |

**[GlobalExceptionHandler.java](backend/src/main/java/com/yunxi/ai/common/exception/GlobalExceptionHandler.java)** — `@RestControllerAdvice`：

| 异常类型 | 返回 code |
|---------|----------|
| `BusinessException` | ex.getCode() |
| `MethodArgumentNotValidException` / `BindException` / `ConstraintViolationException` | 400 |
| `MissingServletRequestParameterException` / `MethodArgumentTypeMismatchException` / `HttpMessageNotReadableException` | 400 |
| `MaxUploadSizeExceededException` | 400（"图片不能超过20MB"） |
| `NoHandlerFoundException` | 404 |
| `HttpRequestMethodNotSupportedException` | 400 |
| 兜底 `Exception` | 500（`log.error` 后返回"系统繁忙"） |

**[DatabaseMigration.java](backend/src/main/java/com/yunxi/ai/common/config/DatabaseMigration.java)** — `@PostConstruct migrate()`，手写 SQL 迁移：
- 建表 `CREATE TABLE IF NOT EXISTS`（幂等）
- 加列 `ensureColumn(table, column, ddl)` 通过 `DatabaseMetaData.getColumns` 探测
- 加索引 `ensureIndex(table, indexName, ddl)` 通过 `DatabaseMetaData.getIndexInfo` 探测
- 约 50 步迁移，覆盖 20+ 张表、列/索引迁移、默认数据（默认管理员、12 个工具分类、60+ AI 工具、5 个 AI 供应商、3 个 AI 模型、16 个文章频道等）、数据修复

**[WebMvcConfig.java](backend/src/main/java/com/yunxi/ai/common/config/WebMvcConfig.java)**：
- `addInterceptors`：注册 `AuthInterceptor`（显式白名单）+ `AdminAuthInterceptor`（`/api/admin/**` 排除 `/api/admin/auth/login`）
- `addResourceHandlers`：`/uploads/**` → `${user.dir}/uploads`
- **未配置 CORS**

**[AuthInterceptor.java](backend/src/main/java/com/yunxi/ai/common/security/AuthInterceptor.java)**：
- `preHandle`：解析 Authorization → `authTokenStore.getUserId(token)` → `CurrentUser.set(new UserSession(userId, token))`
- `afterCompletion`：`CurrentUser.clear()`（**必须**，防线程池复用泄露）

---

## 5. 前端用户端（frontend）

### 5.1 概览

- 工程：`yunxi-ai-frontend`（[frontend/package.json](frontend/package.json)），Vue 3.5 + TypeScript 5.7 + Vite 6.0 + Pinia 2.3 + Vue Router 4.5 + axios 1.7
- 端口：5173（[vite.config.ts](frontend/vite.config.ts)）
- 设计取向：**移动端优先**（`MobileLayout` 包裹 + 底部 `AppTabbar`），路由用 `createWebHistory()`
- 特别点：同时引入 `react` / `react-dom` — 为流式 Markdown 渲染器 `remar-stream` 服务
- 未引入 UI 组件库，全部手写 + CSS 变量

### 5.2 入口与根组件

- [main.ts](frontend/src/main.ts) — 极简入口，引入 `styles.css` + 创建 Vue 应用挂载 Pinia + Router
- [App.vue](frontend/src/App.vue) — 渲染 `<router-view />`，登录后拉取全局公告并模态展示（用 `localStorage` key `yunxi_announcement_read_{userId}_{id}_{version}` 去重）

### 5.3 路由（[router/index.ts](frontend/src/router/index.ts)）

`createWebHistory()`，所有路由组件**懒加载**。主要路由：

| 路径 | 组件 | meta | 说明 |
|---|---|---|---|
| `/home` | `HomeView.vue` | public, showTabbar | 首页 |
| `/templates` | `TemplateView.vue` | public, showTabbar | 模板列表 |
| `/generate/:toolCode` | `GenerateView.vue` | requiresAuth | 工具生成页 |
| `/history` | `HistoryView.vue` | requiresAuth, showTabbar | 历史列表 |
| `/history/:id` | `HistoryDetailView.vue` | requiresAuth | 历史详情 |
| `/profile` | `ProfileView.vue` | public, showTabbar | 我的 |
| `/settings` | `SettingsView.vue` | public | 设置 |
| `/member` | `MemberView.vue` | public | 会员开通 |
| `/agent` 及子路由 | 多个 Agent View | requiresAuth | 代理中心 |
| `/login` `/register` `/forgot-password` | 对应 View | public | 登录/注册/找回 |
| `/tutorial` `/tutorial/:id` | 对应 View | public | 教程 |
| `/privacy` `/terms` `/payment-agreement` | 对应 View | public | 协议 |

**路由守卫**：仅一道 — `to.meta.requiresAuth && !authStore.isLoggedIn` → 跳 `/login?redirect=...`。公开页面（首页/模板/我的）允许游客访问，按需引导登录。

**路由复用与兼容**：
- `/agent/fans` redirect → `/agent/customers`（业务从"粉丝"改口为"客户"）
- `/agent/pay` 复用 `MemberView.vue`（代理开通与会员开通共用一套 UI）

### 5.4 布局与组件

- [MobileLayout.vue](frontend/src/layouts/MobileLayout.vue) — 仅一个 `<slot />`，通过 `showTabbar` prop 切换底部留白，`env(safe-area-inset-bottom)` 适配 iOS 安全区
- [AppTabbar.vue](frontend/src/components/AppTabbar.vue) — 4 个固定项（首页/模板/历史/我的），图标可由后台配置覆盖，加载失败回退默认 PNG，暗色模式自动反色（`filter: brightness(0) invert(1)`），同时预加载首页 4 张大图

### 5.5 状态管理（[stores/](frontend/src/stores/)）

| Store | 存储 key | 职责 |
|-------|---------|------|
| [auth.ts](frontend/src/stores/auth.ts) | `yunxi_token`、`yunxi_user` | 登录态：token + user（含 id/username/nickname/memberLevel/isMember/isAgent/remainGenerateCount 等），`setSession` / `clearToken` |
| [appCache.ts](frontend/src/stores/appCache.ts) | `yunxi_app_cache_v1` | 通用缓存（UI 图标、客服配置、协议页、教程文章），版本号 `CACHE_VERSION = 2`，TTL 24 小时，首屏不闪空 + 失败回退 |
| [toolCache.ts](frontend/src/stores/toolCache.ts) | `yunxi_tool_cache_v1`、`yunxi_template_groups_cache_v1` | 工具详情 + 模板分组缓存，版本号 `CACHE_VERSION = 3`，按搜索词缓存模板分组 |

### 5.6 API 层（[api/](frontend/src/api/)）

**[http.ts](frontend/src/api/http.ts)** — axios 封装：
- `baseURL = import.meta.env.VITE_API_BASE_URL`（dev 由 Vite proxy 兜底）
- `timeout = 60_000`
- 统一响应 `ApiResult<T> { code, message, data, timestamp }`，`code === 0` 为成功
- 请求拦截器：从 `localStorage` 读 `yunxi_token`，注入 `Authorization: Bearer <token>`
- 响应拦截器：业务层 401 或 HTTP 401 → 清 token + 跳 `/login`
- 返回 `body`（ApiResult），业务代码用 `result.data` 取数据

**各模块 API 函数**：

| 文件 | 主要函数 |
|------|---------|
| [auth.ts](frontend/src/api/auth.ts) | `getCaptcha` / `login` / `register` / `emailRegister` / `mobileRegister` / `mobileLogin` / `resetPassword` / `mobileResetPassword` / `sendSms*Code` / `sendEmail*Code` / `getAccountStatus` / `logout`（密码字段均经 `encryptPasswordFields` RSA 加密） |
| [ai.ts](frontend/src/api/ai.ts) | `getHomeTools` / `getToolDetail` / `generate`（180s 超时）/ `generateStream`（**原生 fetch + ReadableStream 自解析 SSE**，支持 `record/chunk/done/error` 四种事件） |
| [history.ts](frontend/src/api/history.ts) | `getHistory(page, pageSize)` / `getHistoryDetail(id)` / `deleteHistory(id)` |
| [template.ts](frontend/src/api/template.ts) | `getTemplateGroups(keyword)` / `getTemplateDetail(toolCode)` |
| [user.ts](frontend/src/api/user.ts) | `getProfile` / `getUserCenter` / `getAgentInvite` / `getAgentIncome` / `getAgentCustomers` / `getAgentRewardOrders` / `changePassword` / `updateNickname` / `updateUsername` / `updateAvatar` / `bindEmail` / `bindMobile` / `updateAlipayAccount` / `getWithdrawals` / `createWithdrawal` / `unbindEmail` |
| [member.ts](frontend/src/api/member.ts) | `getMemberPackages` / `getAgentPackages` |
| [payment.ts](frontend/src/api/payment.ts) | `createPaymentOrder` / `getPaymentConfig` / `getPaymentOrderStatus` / `syncPaymentOrderStatus` |
| [system.ts](frontend/src/api/system.ts) | `getContent(code)` / `getCustomerServiceConfig` / `getUiIconConfig` / `getActiveAnnouncement` / `getTutorialCategories` / `getTutorialArticles` / `getTutorialArticle(id)` / `getArticleChannels` / `submitFeedback` |

### 5.7 工具函数（[utils/](frontend/src/utils/)）

**[passwordCrypto.ts](frontend/src/utils/passwordCrypto.ts)** — RSA 密码加密：
- 加密前缀 `rsa:v1:`（与后端 `PasswordCryptoService` 约定），已加密则**幂等返回**
- `encryptPassword(password)`：GET `/auth/password-public-key` 取公钥 → `crypto.subtle.importKey('spki', ..., { name: 'RSA-OAEP', hash: 'SHA-256' })` → `crypto.subtle.encrypt` → 返回 `rsa:v1:` + base64
- `encryptPasswordFields<T>(data, fields)`：批量加密对象中指定字段（如 `['password','confirmPassword']`）

**[markdown.ts](frontend/src/utils/markdown.ts)** — Markdown 渲染：
- 依赖 `marked` 18 + `dompurify` 3.4 + `highlight.js` 11.11
- 注册 11 种语言（bash/css/html/java/js/json/md/python/sql/ts/vue/xml）
- `marked.use({ gfm: true, breaks: true, renderer })`
- `renderMarkdown(content?)`：`marked.parse` + `DOMPurify.sanitize`
- `markdownToPlainText(content?)`：渲染后取 `innerText`

**[remarStreamRenderer.ts](frontend/src/utils/remarStreamRenderer.ts)** — 流式 Markdown 渲染：
- **工程引入 React 的原因**：`remar-stream` 是 React 组件，通过 `react-dom/client` 的 `createRoot` 挂到 Vue 提供的 DOM 容器
- `createRemarRenderer(container)` 返回 `{ render(options), unmount() }`
- 仅在 [GenerateView.vue](frontend/src/views/GenerateView.vue) 普通生成模式使用；聊天模式仍用 Vue 的 `v-html` + `renderMarkdown`

### 5.8 视图（[views/](frontend/src/views/)）

共 25 个 `.vue` 文件，按功能分组：

| 分组 | 视图 |
|------|------|
| 登录注册 | `LoginView`（支持 password/mobile 模式，按 `getAccountStatus` 探测账号类型）、`RegisterView`、`ForgotPasswordView` |
| 首页 | `HomeView`（hero + 教程入口 + 核心工具卡片 + 文案工具分段，用 toolCache + appCache 首屏缓存）、`ArticleLibraryView`（文章频道，**今日头条抓取功能未完成**） |
| 生成 | `GenerateView`（核心，按 `inputSchema` 动态渲染表单，聊天模式用 `v-html`，普通模式用 remar 流式渲染，失败回退非流式 `generate`） |
| 历史 | `HistoryView`（分页加载，用 appCache 缓存列表）、`HistoryDetailView`（输入 pre + 输出 markdown + 复制 + 删除） |
| 模板 | `TemplateView`（关键词搜索 300ms 防抖，按分组展示，命中 toolCache 即先用缓存） |
| 我的/设置 | `ProfileView`（代理视图 vs 普通用户视图，头像上传）、`SettingsView`（账号信息、改密、绑定/解绑邮箱手机、退出登录）、`CustomerServiceView`（客服二维码，可保存图片）、`FeedbackView` |
| 会员/支付 | `MemberView`（套餐列表 + 支付方式，提交后跳 `payUrl`）、`PaymentAgreementView` |
| 代理 | `AgentView`（开通引导）、`AgentInviteView`（qrcode 生成邀请海报）、`AgentIncomeView`、`AgentFansView`（我的客户）、`AgentRewardOrdersView`、`AgentWithdrawView`、`AgentWithdrawalOrdersView` |
| 教程/协议 | `TutorialView`、`TutorialDetailView`、`PrivacyView`、`TermsView` |

### 5.9 依赖（[package.json](frontend/package.json)）

| 依赖 | 版本 | 用途 |
|---|---|---|
| `vue` | ^3.5.13 | 框架 |
| `vue-router` | ^4.5.0 | 路由 |
| `pinia` | ^2.3.0 | 状态管理 |
| `axios` | ^1.7.9 | HTTP 客户端 |
| `marked` | ^18.0.5 | Markdown 解析 |
| `dompurify` | ^3.4.9 | XSS 净化 |
| `highlight.js` | ^11.11.1 | 代码高亮 |
| `qrcode` | ^1.5.4 | 邀请二维码生成 |
| `remar-stream` | ^0.1.5 | 流式 Markdown React 组件 |
| `react` / `react-dom` | ^18.3.1 | remar-stream 运行时依赖 |

devDependencies：`vite` ^6.0.5、`@vitejs/plugin-vue` ^5.2.1、`vue-tsc` ^2.1.10、`typescript` ^5.7.2。

**Scripts**：`dev`（`vite --host 0.0.0.0`）、`build`（`vue-tsc --noEmit && vite build`）、`preview`、`typecheck`。

### 5.10 构建配置（[vite.config.ts](frontend/vite.config.ts)）

```ts
export default defineConfig({
  plugins: [vue()],
  resolve: { alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) } },
  server: {
    port: 5173,
    proxy: {
      '/api': { target: 'http://localhost:8080', changeOrigin: true },
      '/uploads': { target: 'http://localhost:8080', changeOrigin: true }
    }
  }
});
```

- **dev 端口 5173**
- **后端代理**：`/api` 与 `/uploads` 都转发到 `http://localhost:8080`，`changeOrigin: true`
- **生产构建**：必须通过环境变量 `VITE_API_BASE_URL` 注入完整域名，否则 axios 会请求当前域的 `/api`

---

## 6. 前端管理端（frontend-admin）

### 6.1 概览

- 工程：`yunxi-ai-admin`（[frontend-admin/package.json](frontend-admin/package.json)），Vue 3.5 + TypeScript 5.9 + Vite 6.4 + Pinia 3.0 + Vue Router 4.6 + axios 1.13 + **Element Plus 2.11**
- 端口：5174（[vite.config.ts](frontend-admin/vite.config.ts)）
- 极简依赖：6 个运行时依赖，无图表/富文本/国际化/测试框架

### 6.2 入口与根组件

- [main.ts](frontend-admin/src/main.ts) — 9 行装配：`createApp(App).use(createPinia()).use(router).use(ElementPlus).mount('#app')`
- [App.vue](frontend-admin/src/App.vue) — 仅 3 行，纯 `<RouterView />`，布局职责下放到 `AdminLayout.vue`

### 6.3 路由（[router/index.ts](frontend-admin/src/router/index.ts)）

`createWebHistory()`，主要路由：

| 路径 | 组件 | 说明 |
|---|---|---|
| `/login` | `LoginView.vue` | 公开 |
| `/` | `AdminLayout.vue` | 父级，`requiresAuth=true`，redirect → `/dashboard` |
| `/dashboard` | `DashboardView.vue` | 仪表盘 |
| `/users` `/members` `/agents` | 对应 View | 用户运营 |
| `/models` `/tools` | 对应 View | 系统管理（模型/工具） |
| `/generations` | `GenerationsView.vue` | 业务记录 |
| `/announcements` `/article-channels` `/tutorials` `/content-settings` `/mail-center` `/sms-settings` `/account` | 对应 View | 系统管理 |
| `/payment-online` `/payment-orders` `/payment-refunds` `/payment-withdrawals` `/payment-report` | 对应 View | 支付管理 |
| `/feedbacks` | `FeedbacksView.vue` | 用户运营 |

**路由守卫**：
- 未登录访问受保护路由 → 跳 `/login`
- 已登录访问 `/login` → 跳 `/dashboard`

### 6.4 布局（[AdminLayout.vue](frontend-admin/src/layouts/AdminLayout.vue)）

Element Plus `el-container` 三段式：左 220px 侧边栏 + 右（header + main）。

**侧边栏菜单结构**：

```
仪表盘
系统管理：模型 / 工具 / 文章频道 / 教程 / 内容配置 / 邮件 / 短信 / 公告 / 账号设置
用户运营：用户 / 会员 / 代理 / 意见反馈
支付管理：支付设置 / 订单 / 退款 / 提现 / 订单报表
业务记录：生成记录
```

Header：左侧当前页标题（`titles` 映射表），右侧 `el-dropdown` 显示用户名 + 退出登录。

### 6.5 状态管理（[stores/auth.ts](frontend-admin/src/stores/auth.ts)）

Pinia Options Store，`id='adminAuth'`。

| Key | 含义 |
|---|---|
| `yunxi_admin_token` | 管理员 token |
| `yunxi_admin_name` | 管理员用户名 |

State 启动时从 localStorage 恢复，`isLoggedIn = Boolean(state.token)`，Actions：`setSession(token, username)` / `clearSession()`。导出常量 `ADMIN_TOKEN_KEY` 供 `http.ts` 直接读取 token（避免循环依赖 store）。

### 6.6 API 层（[api/](frontend-admin/src/api/)）

**[http.ts](frontend-admin/src/api/http.ts)** — axios 封装：
- `baseURL: '/api'`，`timeout: 60000`
- 类型：`ApiResult<T>`、`PageResponse<T>`
- 请求拦截器：从 `localStorage` 读 `ADMIN_TOKEN_KEY`，注入 `Authorization: Bearer xxx`
- 响应拦截器：
  - `responseType === 'blob'` 时绕过业务码解析（用于 `exportPendingWithdrawalExcel`）
  - 业务码非 0 视为失败，`code === 401` → 清 token + `window.location.href = '/login'`
  - 成功返回 `ApiResult<T>` 整体

**[admin.ts](frontend-admin/src/api/admin.ts)** — 806 行，先定义 30+ 个 TS 接口，然后是按域分组的 90+ 个 API 函数（所有路径以 `/admin/` 开头）：

| 域 | 主要函数 |
|---|---|
| 认证 | `login` / `getAdminProfile` / `updateAdminProfile` |
| 仪表盘 | `getStats` |
| 用户 | `getUsers` / `createUser` / `updateUser` / `updateUserStatus` / `deleteUser` / `batchDeleteUsers`（参数 `identityType: ALL/MEMBER/AGENT/NON_MEMBER`） |
| 代理 | `getAgents` / `createAgentReward` / `updateAgent` / `getAgentRewardConfig` / `updateAgentRewardConfig` |
| 工具 | `getTools` / `createTool` / `updateTool` / `updateToolEnabled` / `deleteTool` / `batchDeleteTools` + 工具分类 CRUD + `updateToolCategoryModel` |
| 模型 | `getModels` / `createModel` / `updateModel` / `testModel` / `updateModelEnabled` / `deleteModel` / `batchDeleteModels` + 供应商 CRUD |
| 会员 | `getMemberPackages` / `getFreeTrialGenerateCount` / `updateFreeTrialGenerateCount` + 套餐 CRUD（参数 `packageType: MEMBER/AGENT`） |
| 生成记录 | `getGenerations` / `batchDeleteGenerations` |
| 公告 | `getAnnouncements` + CRUD + `batchDeleteAnnouncements` |
| 教程 | 分类 CRUD + 文章 CRUD |
| 文章频道 | CRUD + 启停 |
| 支付 | `getPaymentConfig` / `updatePaymentConfig` / `getPaymentOrders` / `getPaymentRefunds` / `getPaymentReport` / `getWithdrawals` / `updateWithdrawalStatus` / `updateWithdrawalStatuses` / `batchDeleteWithdrawals` / `exportPendingWithdrawalExcel`（blob） |
| 内容配置 | `getAdminContent(code)` / `updateAdminContent` / `getCustomerServiceConfig` / `updateCustomerServiceConfig`（`AdminContentCode: TERMS/PRIVACY/AGENT_NOTICE/PAYMENT_AGREEMENT/WITHDRAWAL_RULES/REWARD_RULES/GENERATE_RESULT_HINT`） |
| 系统设置 | 邮件配置 / 短信配置 / 邮件模板 CRUD + 激活 / `sendCustomMail` / UI 图标配置 / `uploadImage` |
| 反馈 | `getFeedback` / `updateFeedbackStatus` / `batchDeleteFeedback` |

### 6.7 工具函数

[utils/date.ts](frontend-admin/src/utils/date.ts) — `formatDateTime(value)` 输出 `YYYY/MM/DD HH:mm`，空值返回 `'-'`，非法日期原样返回。

### 6.8 视图（[views/](frontend-admin/src/views/)）

共 22 个 `.vue` 视图 + 1 个子目录组件：

| 视图 | 路由 | 作用 |
|---|---|---|
| `LoginView.vue` | `/login` | 管理员登录 |
| `DashboardView.vue` | `/dashboard` | 统计卡片（总用户/今日新增/会员/工具/生成/成功率/token 用量） |
| `UsersView.vue` | `/users` | 用户列表，支持 `identityType` 筛选，新增/编辑/封禁解封/单删/批删 |
| `MembersView.vue` | `/members` | 会员套餐管理，区分 MEMBER/AGENT，含免费试用次数配置 |
| `AgentsView.vue` | `/agents` | 代理列表 + 奖励规则配置 |
| `ModelsView.vue` | `/models` | 模型与供应商管理，支持 `testModel()` 连通性测试 |
| `ToolsView.vue` | `/tools` | 工具与分类管理，分类可绑定模型 |
| `GenerationsView.vue` | `/generations` | 生成记录列表，按 status/keyword 筛选 |
| `AnnouncementsView.vue` | `/announcements` | 公告 CRUD + 启停 |
| `ArticleChannelsView.vue` | `/article-channels` | 文章频道 CRUD + 启停 + 热度排序 |
| `TutorialsView.vue` | `/tutorials` | 教程分类 + 文章 CRUD |
| `MailCenterView.vue` | `/mail-center` | 邮件配置 + 多模板管理 + 自定义群发 |
| `SmsSettingsView.vue` | `/sms-settings` | 短信服务商配置 + 多场景模板编号 |
| `PaymentOnlineView.vue` | `/payment-online` | 支付配置（微信 H5 / 支付宝 H5） |
| `PaymentOrdersView.vue` | `/payment-orders` | 订单管理（复用 `PaymentOrderTable.vue`，mode='orders'） |
| `PaymentRefundsView.vue` | `/payment-refunds` | 退款管理（复用 `PaymentOrderTable.vue`，mode='refunds'） |
| `PaymentWithdrawalsView.vue` | `/payment-withdrawals` | 提现审核，单条/批量改状态、导出 Excel |
| `PaymentReportView.vue` | `/payment-report` | 订单报表 |
| `ContentSettingsView.vue` | `/content-settings` | 7 类静态内容编辑 + 客服二维码配置 |
| `FeedbacksView.vue` | `/feedbacks` | 反馈列表 + 状态更新 + 批删 |
| `AccountView.vue` | `/account` | 管理员资料编辑 + 改密 |

**[payment/PaymentOrderTable.vue](frontend-admin/src/views/payment/PaymentOrderTable.vue)** — 被订单/退款视图共用的可复用表格组件，Props `{ title, mode: 'orders' | 'refunds' }`，支持关键词/状态/支付方式筛选（300ms 防抖）、单删/批删（带页码回退）、状态文案与 `el-tag` 类型映射。

### 6.9 依赖与构建

**依赖**：`vue` ^3.5.25、`vue-router` ^4.6.3、`pinia` ^3.0.4、`element-plus` ^2.11.9、`@element-plus/icons-vue` ^2.3.1、`axios` ^1.13.2。

devDependencies：`vite` ^6.4.2、`@vitejs/plugin-vue` ^5.2.4、`typescript` ^5.9.3、`vue-tsc` ^3.1.8。

**[vite.config.ts](frontend-admin/vite.config.ts)**：

```ts
export default defineConfig({
  base: '/',
  plugins: [vue()],
  resolve: { alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) } },
  server: {
    port: 5174,
    proxy: {
      '/api': { target: 'http://localhost:8080', changeOrigin: true },
      '/uploads': { target: 'http://localhost:8080', changeOrigin: true }
    }
  }
});
```

- **dev 端口 5174**
- **后端代理**：`/api` 与 `/uploads` 都转发到 `http://localhost:8080`

---

## 7. 数据模型

### 7.1 后端实体类（普通 POJO，由 JdbcTemplate 映射）

#### [AdminAccount](backend/src/main/java/com/yunxi/ai/module/admin/AdminAccount.java)（表 `admin_account`）
```
id / username / passwordHash
```

#### [UserAccount](backend/src/main/java/com/yunxi/ai/module/user/UserAccount.java)（表 `sys_user`）
```
id / username / passwordHash / mobile / email / nickname / avatarUrl
memberLevel / isMember / memberExpireTime
agentLevel / isAgent / agentExpireTime
remainGenerateCount / status
alipayRealName / alipayAccount
```

#### [AiTool](backend/src/main/java/com/yunxi/ai/module/ai/AiTool.java)（表 `ai_tool`）
| 字段 | 类型 | 列 | 含义 |
|------|------|------|------|
| `id` | Long | id | 主键 |
| `code` | String | code | 工具编码（如 `LINK_REWRITE`、`AI_GIRLFRIEND`） |
| `name` | String | name | 展示名 |
| `description` | String | description | 描述 |
| `icon` | String | icon | 图标 |
| `category` | String | category | 分类编码（如 `HOME_CORE`） |
| `modelCode` | String | model_code | 绑定模型编码 |
| `inputSchema` | String | input_schema | 表单 JSON（数组，含 `field/label/type/required`） |
| `promptTemplate` | String | prompt_template | Prompt 模板（含 `{field}` 占位符） |
| `sortOrder` | Integer | sort_order | 排序 |
| `enabled` | Integer | enabled | 1=启用 |

#### [AiToolCategory](backend/src/main/java/com/yunxi/ai/module/ai/AiToolCategory.java)（表 `ai_tool_category`）
```
id / code / name / description / sortOrder / enabled
```
> `HOME_CORE` 为首页专用分类，模板列表会排除。

#### [AiModel](backend/src/main/java/com/yunxi/ai/module/ai/AiModel.java)（表 `ai_model`）
| 字段 | 类型 | 含义 |
|------|------|------|
| `id` | Long | 主键 |
| `code` | String | 模型编码 |
| `name` | String | 展示名 |
| `provider` | String | 提供方：`MOCK / DEEPSEEK / DOUBAO / XIAOMI` 等 |
| `modelName` | String | API 调用传的 `model` 字段 |
| `baseUrl` | String | 接口地址（空则按 provider 取默认） |
| `apiKey` | String | 明文密钥 |
| `apiKeyEnv` | String | 环境变量名（优先级高于 apiKey） |
| `temperature` | Double | 温度 |
| `maxTokens` | Integer | 最大 token |
| `systemPrompt` | String | system message |
| `sortOrder` | Integer | 排序 |
| `enabled` | Integer | 启用标志 |

#### [GenerationRecord](backend/src/main/java/com/yunxi/ai/module/generation/GenerationRecord.java)（表 `ai_generation_record`）
```
id / userId / toolCode / toolIcon / title
inputContent / promptContent / outputContent
modelName / tokenUsage / status / errorMessage
createdAt / updatedAt
```
> `status` 取值：`PENDING / SUCCESS / FAILED`（字符串约定，非枚举）

#### [AdminSession](backend/src/main/java/com/yunxi/ai/module/admin/AdminSession.java) / [FetchedArticle](backend/src/main/java/com/yunxi/ai/module/generation/FetchedArticle.java)
不可变值对象：`(username, token)` / `(url, title, content)`。

### 7.2 枚举说明

**项目未使用传统 Java enum 表示业务枚举**（`AiModel`/`AiToolCategory` 等均为 POJO），`provider`/`category`/`status` 都是字符串字面量约定：

- `provider`：`MOCK / DEEPSEEK / DOUBAO / XIAOMI / ALIYUN / ALIYUN_SMS / DYSMS / ALIYUN_DYPNS / DYPNS`
- `category`：`HOME_CORE`（首页专用）+ 其他模板分类
- `status`：`PENDING / SUCCESS / FAILED`
- 短信场景：`LOGIN / CHANGE_MOBILE / RESET_PASSWORD / BIND_MOBILE / VERIFY_BOUND_MOBILE`
- 邮件场景：`REGISTER / BIND_EMAIL / UNBIND_EMAIL / RESET_PASSWORD`

唯一真正的 Java 枚举是 [ErrorCode](backend/src/main/java/com/yunxi/ai/common/api/ErrorCode.java)。

### 7.3 前端关键类型

用户端 [auth.ts](frontend/src/stores/auth.ts) `AuthUserState`：`id / username / mobile? / email? / nickname / avatarUrl? / memberLevel / isMember? / isAgent? / memberExpireTime? / remainGenerateCount / createdAt? / alipayRealName? / alipayAccount?`

用户端 [ai.ts](frontend/src/api/ai.ts) `AiToolInputField`：`field / label / type: input|textarea|select|number / required / placeholder / options / defaultValue`

管理端 [admin.ts](frontend-admin/src/api/admin.ts) 定义 30+ 个 TS 接口（`AdminUser`、`AdminTool`、`AdminModel`、`AdminProvider`、`AdminMemberPackage`、`AdminGeneration`、`AdminPaymentOrder`、`AdminWithdrawal`、`AdminAgent`、`AdminAgentRewardConfig` 等）。

### 7.4 数据库表清单（DatabaseMigration 自动创建）

| 表 | 用途 |
|----|------|
| `admin_account` | 管理员账号 |
| `auth_token` | 用户 Token（DB 存储） |
| `sys_user` | 系统用户 |
| `ai_tool` / `ai_tool_category` / `ai_model` / `ai_provider` | AI 工具与模型 |
| `ai_generation_record` | 生成记录 |
| `member_package` / `member_order` | 会员套餐与订单 |
| `agent_commission_record` / `agent_withdrawal_order` | 代理佣金与提现 |
| `email_verification_code` / `sms_verification_code` | 验证码 |
| `app_content` / `app_config` / `app_announcement` | 应用内容/配置/公告 |
| `tutorial_category` / `tutorial_article` / `article_channel` | 教程与频道 |
| `mail_template` / `user_feedback` / `profile_menu` | 邮件模板/反馈/菜单 |

---

## 8. 依赖关系

### 8.1 后端 Maven 依赖（[pom.xml](backend/pom.xml)）

| 依赖 | 版本 | 用途 |
|------|------|------|
| `spring-boot-starter-parent` | 2.7.18 | 父 POM |
| `spring-boot-starter-web` | - | Web MVC |
| `spring-boot-starter-validation` | - | `@Valid` 参数校验 |
| `spring-boot-starter-jdbc` | - | JdbcTemplate |
| `spring-boot-starter-mail` | - | 邮件发送 |
| `spring-security-crypto` | - | `BCryptPasswordEncoder`（**未引入完整 Spring Security**） |
| `mysql-connector-java` | 5.1.49 | MySQL 驱动（兼容 5.5.62） |
| `alipay-sdk-java` | 4.40.272 | 支付宝 SDK |
| `spring-boot-starter-test` | - | 测试（test scope） |

**未引入的依赖**：无 Redis、无 JPA/MyBatis、无 Spring Security、无独立 AI SDK、无 Flyway/Liquibase。

### 8.2 前端依赖对比

| 维度 | 用户端 frontend | 管理端 frontend-admin |
|------|----------------|----------------------|
| UI 库 | 无（全手写 + CSS 变量） | Element Plus 2.11 |
| Markdown | marked + dompurify + highlight.js + remar-stream | 无 |
| React 依赖 | 有（remar-stream 需要） | 无 |
| 二维码 | qrcode | 无 |
| 端口 | 5173 | 5174 |
| Pinia 版本 | 2.3 | 3.0 |
| 视图数 | 25 | 22 |

### 8.3 后端模块间依赖方向

```
generation ──反向依赖──→ ai (AiModel/AiModelRepository/AiTool/AiToolRepository)
generation ──反向依赖──→ user (UserAccount/UserRepository)
generation ──反向依赖──→ auth (CurrentUser/UserSession)
admin ──依赖──→ generation (RoutingAiProvider，用于 testModel)
admin ──依赖──→ ai (AiModel/AiTool 实体)
payment ──依赖──→ user (UserRepository，权益发放)
system ──依赖──→ auth (MailDeliveryService 被邮件验证码调用)
```

`ai` 模块本身不反向依赖 `generation`，依赖方向单向。

### 8.4 前后端 API 契约

- 统一响应 `ApiResult<T> { code, message, data, timestamp }`，`code === 0` 为成功
- 前端 axios 拦截器返回 `body`（ApiResult），业务代码用 `result.data` 取数据
- 401 处理：前端拦截器清 token + 跳 `/login`
- SSE 流式：前端用原生 fetch（非 axios）+ ReadableStream 自解析，支持 `record/chunk/done/error` 四种事件
- 密码加密：前端 `encryptPasswordFields` RSA 加密 → 后端 `PasswordCryptoService.decryptIfEncrypted` 解密，前缀 `rsa:v1:` 约定

---

## 9. 配置说明

### 9.1 后端配置（[application.yml](backend/src/main/resources/application.yml)）

```yaml
server:
  port: 8080
spring:
  profiles:
    active: dev
  datasource:
    url: jdbc:mysql://localhost:3306/yunxi_ai?useUnicode=true&characterEncoding=utf8&useSSL=false
    username: root
    password:
    driver-class-name: com.mysql.jdbc.Driver
  servlet:
    multipart:
      max-file-size: 20MB
      max-request-size: 22MB
  mvc:
    throw-exception-if-no-handler-found: true
  web:
    resources:
      add-mappings: false
yunxi:
  email:
    from: ${MAIL_FROM:${MAIL_USERNAME:}}
    sender-name: ${MAIL_SENDER_NAME:云羲AI}
    code-expire-minutes: ${MAIL_CODE_EXPIRE_MINUTES:10}
  sms:
    enabled: ${SMS_ENABLED:false}
    provider: ${SMS_PROVIDER:}
    access-key-id: ${SMS_ACCESS_KEY_ID:}
    access-key-secret: ${SMS_ACCESS_KEY_SECRET:}
    sign-name: ${SMS_SIGN_NAME:云羲AI}
    template-code: ${SMS_TEMPLATE_CODE:}
  ai:
    default-model-code: ${YUNXI_AI_DEFAULT_MODEL_CODE:DEEPSEEK_REASONER}
    deepseek:
      api-key: ${DEEPSEEK_API_KEY:}
      default-base-url: ${DEEPSEEK_BASE_URL:https://api.deepseek.com}
  payment:
    wechat: { h5-enabled, mch-id, app-id, api-v3-key, private-key-path, notify-url }
    alipay: { h5-enabled, app-id, private-key, public-key, gateway-url, notify-url }
  admin:
    # 默认 admin / Admin@123，仅在 admin_account 表为空时由 DatabaseMigration 写入一次
```

### 9.2 前端配置

用户端 [vite.config.ts](frontend/vite.config.ts) 与管理端 [vite.config.ts](frontend-admin/vite.config.ts) 一致采用 Vite proxy：

| 工程 | 端口 | 代理 |
|------|------|------|
| frontend | 5173 | `/api` `/uploads` → `http://localhost:8080` |
| frontend-admin | 5174 | `/api` `/uploads` → `http://localhost:8080` |

- 用户端 `baseURL = import.meta.env.VITE_API_BASE_URL`（dev 由 proxy 兜底，生产必须注入完整域名）
- 管理端 `baseURL = '/api'`（固定）

### 9.3 关键环境变量速查

| 变量 | 用途 | 默认值 |
|------|------|--------|
| `DEEPSEEK_API_KEY` | DeepSeek API Key | 空 |
| `DEEPSEEK_BASE_URL` | DeepSeek Base URL | `https://api.deepseek.com` |
| `YUNXI_AI_DEFAULT_MODEL_CODE` | 默认模型编码 | `DEEPSEEK_REASONER` |
| `MAIL_HOST` / `MAIL_USERNAME` / `MAIL_PASSWORD` | 邮件 SMTP | 空 |
| `SMS_ENABLED` / `SMS_PROVIDER` / `SMS_ACCESS_KEY_ID` / `SMS_ACCESS_KEY_SECRET` | 短信 | false / 空 |
| `ALIPAY_*` / `WECHAT_*` | 支付配置 | false / 空 |
| `VITE_API_BASE_URL`（用户端） | 生产环境 API 域名 | 空（dev 由 proxy 兜底） |

---

## 10. 安全机制

### 10.1 后端双拦截器链

| 拦截器 | 文件 | 拦截路径 | 上下文 |
|--------|------|----------|--------|
| `AuthInterceptor` | [AuthInterceptor.java](backend/src/main/java/com/yunxi/ai/common/security/AuthInterceptor.java) | 显式白名单（见下） | 写入 `CurrentUser`，`afterCompletion` 清理 |
| `AdminAuthInterceptor` | [AdminAuthInterceptor.java](backend/src/main/java/com/yunxi/ai/module/admin/AdminAuthInterceptor.java) | `/api/admin/**`（排除 `/api/admin/auth/login`） | **不写上下文**，仅校验 |

**AuthInterceptor 显式白名单**（仅以下路径需登录，其他默认放行）：
```
/api/auth/logout
/api/user/profile, /password, /nickname, /username, /avatar
/api/user/email-code, /email/unbind-code, /email, /mobile-code, /mobile
/api/user/alipay-account
/api/user/agent/invite, /income, /fans, /customers, /reward-orders
/api/user/withdrawals
/api/payment/orders, /api/payment/orders/**
/api/ai/generate, /api/ai/generate/stream
/api/history/**
```

> `/api/auth/*`（除 logout）、`/api/ai/tools/*`、`/api/templates/*`、`/api/member/*`、`/api/health` 等公开接口默认放行。

### 10.2 Token 存储双轨制

| 端 | 存储 | TTL | 实现 | 多实例支持 |
|----|------|-----|------|-----------|
| 用户端 | 数据库 `auth_token` 表 | 7 天 | `InMemoryAuthTokenStore`（**命名误导，实际入库**） | ✅ 支持 |
| 管理端 | 内存 `ConcurrentHashMap` | 12 小时 | `InMemoryAdminTokenStore`（真内存） | ❌ 不共享 |

token 格式：`UUID.randomUUID()` 去横线（32 位 hex）。

### 10.3 密码加密（前后端协同）

**两层加密设计**：

1. **传输层**（前端 [passwordCrypto.ts](frontend/src/utils/passwordCrypto.ts) + 后端 [PasswordCryptoService](backend/src/main/java/com/yunxi/ai/module/auth/PasswordCryptoService.java)）：
   - 前端 GET `/auth/password-public-key` 取公钥 → `crypto.subtle` RSA-OAEP-SHA256 加密 → 加 `rsa:v1:` 前缀
   - 后端 `@PostConstruct init()` 每次启动重新生成 2048 位 RSA 密钥对，**不持久化**（前端需重新拉公钥）
   - `decryptIfEncrypted` 仅解密 `rsa:v1:` 前缀，否则原样返回（兼容旧客户端）
   - 前端 `encryptPassword` 检测前缀，已加密则**幂等返回**（避免二次加密）

2. **存储层**（[SecurityBeanConfig](backend/src/main/java/com/yunxi/ai/common/config/SecurityBeanConfig.java)）：
   - `BCryptPasswordEncoder`，所有密码哈希存储

**密码长度策略**（不一致，需注意）：
- 用户：8-16 位（`AuthService.validatePassword`）
- 管理员：8-32 位（`AdminService.validatePassword`）

### 10.4 验证码机制

| 类型 | 实现 | TTL | 存储 | 场景 |
|------|------|-----|------|------|
| 图形验证码 | `CaptchaService`（纯 JDK） | 5 分钟 | 内存 `ConcurrentHashMap` | 注册/登录/找回密码 |
| 邮箱验证码 | `EmailVerificationService` | 10 分钟 | DB（BCrypt 哈希） | REGISTER/BIND_EMAIL/UNBIND_EMAIL/RESET_PASSWORD |
| 短信验证码 | `SmsVerificationService` | 10 分钟 | DB（BCrypt 哈希） | LOGIN/CHANGE_MOBILE/RESET_PASSWORD/BIND_MOBILE/VERIFY_BOUND_MOBILE |

- 邮箱/短信验证码均 **60 秒发送间隔**
- 验证码 BCrypt 哈希入库，不存明文
- 一次性消费

### 10.5 前端 Token 处理

| 工程 | 存储 key | 注入方式 | 401 处理 |
|------|---------|---------|---------|
| 用户端 | `yunxi_token`、`yunxi_user` | axios 请求拦截器注入 `Authorization: Bearer` | 清 token + `window.location.href = '/login'` |
| 管理端 | `yunxi_admin_token`、`yunxi_admin_name` | 同上 | 同上 |
| 用户端 SSE | 同上 | **手动注入**（fetch 不能复用 axios 拦截器） | 同上 |

### 10.6 异常统一处理与数据隔离

- 业务层抛 `BusinessException(ErrorCode.XXX, "说明")` → [GlobalExceptionHandler](backend/src/main/java/com/yunxi/ai/common/exception/GlobalExceptionHandler.java) 捕获 → 返回 `ApiResult.fail(code, message)`
- 用户只能访问自己的生成记录（`GenerationRecordRepository.findByIdAndUserId` / `deleteByIdAndUserId` 强制带 userId 过滤），访问他人记录返回 `code=404`
- 前端拦截器统一处理业务码非 0，401 自动跳登录

### 10.7 静态资源

`/uploads/**` → `${user.dir}/uploads`，用于头像、图片上传。上传大小上限 20MB。前端 Vite proxy 也代理 `/uploads` 到后端 8080。

---

## 11. 运行方式

### 11.1 环境要求

- **JDK**：1.8
- **Maven**：用于后端构建
- **Node.js**：用于前端构建（建议 18+，Vite 6 要求）
- **MySQL**：5.5.62+（驱动 5.1.49）
- **端口**：后端 8080、用户端 5173、管理端 5174

### 11.2 数据库准备

```sql
CREATE DATABASE yunxi_ai DEFAULT CHARACTER SET utf8mb4;
```

> 无需手动建表。[DatabaseMigration](backend/src/main/java/com/yunxi/ai/common/config/DatabaseMigration.java) 启动时自动建表 + 补列 + 插默认数据，全部幂等。

### 11.3 后端启动

```bash
cd backend
mvn spring-boot:run

# 或先打包再运行
mvn -DskipTests package
java -jar target/yunxi-ai-backend-0.0.1-SNAPSHOT.jar
```

### 11.4 前端启动

```bash
# 用户端
cd frontend
npm install
npm run dev        # http://localhost:5173

# 管理端
cd frontend-admin
npm install
npm run dev        # http://localhost:5174/login
```

### 11.5 接入真实 AI 模型

默认使用 `MOCK_DEFAULT`，返回模拟结果。接入 DeepSeek：

```powershell
$env:DEEPSEEK_API_KEY="你的 DeepSeek API Key"
$env:YUNXI_AI_DEFAULT_MODEL_CODE="DEEPSEEK_CHAT"
mvn spring-boot:run
```

也可保留默认，在管理后台「模型管理 / 工具管理」把某个 AI 工具绑定到 `DEEPSEEK_CHAT` 或 `DEEPSEEK_REASONER`。

### 11.6 默认管理员

- 用户名：`admin`
- 密码：`Admin@123`

> 由 [DatabaseMigration.ensureDefaultAdmin](backend/src/main/java/com/yunxi/ai/common/config/DatabaseMigration.java) 在 `admin_account` 表为空时写入一次。生产环境应通过配置覆盖并强制改密。

### 11.7 健康检查

```http
GET http://localhost:8080/api/health
```

返回：
```json
{"code":0,"message":"success","data":{"status":"ok","service":"yunxi-ai-backend"}}
```

### 11.8 测试

```bash
cd backend
mvn test
```

测试覆盖（见 [README.md](backend/README.md)）：健康检查、业务异常、参数校验、图形验证码、注册/登录、错误验证码拦截、受保护接口 401、首页工具、工具详情 inputSchema、模板分组/搜索、不存在工具 20001、生成扣次数、历史列表/详情/删除、管理员登录与管理端接口。

### 11.9 生产构建

```bash
# 后端
cd backend && mvn -DskipTests package

# 用户端（需设置 VITE_API_BASE_URL）
cd frontend && VITE_API_BASE_URL=https://api.example.com npm run build

# 管理端
cd frontend-admin && npm run build
```

构建产物：`backend/target/*.jar`、`frontend/dist/`、`frontend-admin/dist/`。`deploy-package/` 目录含打包好的 `admin-dist.zip` 与 `frontend-dist.zip`。

---

## 12. 设计要点与注意事项

### 12.1 命名误导（review 时需注意）

- `InMemoryAuthTokenStore` 实为 **DB 存储**（操作 `auth_token` 表）
- `InMemoryAdminTokenStore` 才是**真内存** `ConcurrentHashMap`
- `DeepSeekClient` 实际是 **OpenAI 兼容通用客户端**，支持 DeepSeek/豆包/小米 MiMo/任意 baseUrl
- `AiProvider` 接口只声明 `chat`，`RoutingAiProvider` 并非 `implements AiProvider`，而是独立 `@Component`

### 12.2 多实例部署风险

- 管理员 token 内存存储，多实例下不共享，登录后请求打到另一实例会失效
- 用户 token 走 DB 可共享
- RSA 密钥对每次启动重生，多实例间公钥不一致
- 前端 token 存 `localStorage`，多标签页间不共享登录态（除非用 `storage` 事件同步）

### 12.3 数据库迁移特性

- 非事务性，中途失败会留下半完成状态
- 每次启动都跑全部 `ensure*` 方法，依赖幂等性
- `upsertDefaultTool` 在工具已存在时直接跳过，不会更新 prompt/schema；需独立的 `ensure*` 方法做覆盖式修复
- 无版本号管理

### 12.4 安全相关

- `AdminProperties` 默认密码 `Admin@123` 硬编码，生产环境必须覆盖
- 密码长度策略不一致（用户 8-16，管理员 8-32）
- 邮箱登录仅当用户存在时才校验图形验证码（防探测账号），手机号登录强制校验——策略不一致
- `WebMvcConfig` 未配置 CORS，跨域靠 Vite proxy（开发）或反向代理（生产）
- 阿里云短信手写签名（未引入官方 SDK），签名算法需保持与阿里云文档同步

### 12.5 性能相关

- `cleanupDuplicateRoleChatHistory` 用三层嵌套子查询 + `EXISTS`，历史数据量大时可能慢
- `ArticleContentFetcher` 的无头浏览器渲染是同步阻塞（20s 超时），可能占用线程
- `StreamChunkBuffer` 的 batching（24 字符/换行/80ms）降低 SSE 帧数

### 12.6 前端设计取舍

- **流式生成走原生 fetch 而非 axios**：axios 对 `ReadableStream` 支持不友好，[ai.ts](frontend/src/api/ai.ts) 直接用 `fetch` + `getReader()` 解析 SSE，并自行处理 401 跳登录（与 `http.ts` 拦截器逻辑重复一次，是已知重复）
- **React 嵌套在 Vue 内**：[remarStreamRenderer.ts](frontend/src/utils/remarStreamRenderer.ts) 用 `createRoot` 把 React 组件挂到 Vue 提供的 DOM 节点，仅在普通生成结果区使用；聊天消息仍用 Vue 的 `v-html` + `renderMarkdown`
- **缓存三件套**：`appCache`（通用）、`toolCache`（工具+模板分组）、`auth`（token+user）各自独立 storage key，版本号也独立（`appCache v2`、`toolCache v3`），互不影响升级
- **密码加密幂等**：`encryptPassword` 检测 `rsa:v1:` 前缀，已加密则原样返回
- **路由兼容**：`/agent/fans` → `/agent/customers` 重定向；`/agent/pay` 复用 `MemberView.vue`
- **公告去重 key 含版本字段**：后台改一次公告就全员重弹一次
- **README 滞后**：用户端 README 称「当前不使用手机号和短信验证码」，但 `auth.ts` 与 `LoginView.vue` 已完整支持短信/邮箱通道

### 12.7 兼容性设计

- `AuthTokenResolver.resolve` 兼容前端直接传 token 不带 `Bearer ` 前缀
- `PasswordCryptoService.decryptIfEncrypted` 兼容未加密的旧客户端
- `DeepSeekClient.apiKey` 三级回退（model.apiKey → 环境变量 → DeepSeek 默认配置）

---

## 附录：关键路径速查

### 后端

| 关注点 | 文件路径 |
|--------|----------|
| 启动入口 | [YunxiAiApplication.java](backend/src/main/java/com/yunxi/ai/YunxiAiApplication.java) |
| 数据库迁移 | [DatabaseMigration.java](backend/src/main/java/com/yunxi/ai/common/config/DatabaseMigration.java) |
| 拦截器配置 | [WebMvcConfig.java](backend/src/main/java/com/yunxi/ai/common/config/WebMvcConfig.java) |
| 统一响应 | [ApiResult.java](backend/src/main/java/com/yunxi/ai/common/api/ApiResult.java) |
| 错误码 | [ErrorCode.java](backend/src/main/java/com/yunxi/ai/common/api/ErrorCode.java) |
| 异常处理 | [GlobalExceptionHandler.java](backend/src/main/java/com/yunxi/ai/common/exception/GlobalExceptionHandler.java) |
| 用户认证 | [AuthService.java](backend/src/main/java/com/yunxi/ai/module/auth/AuthService.java) |
| 密码加密 | [PasswordCryptoService.java](backend/src/main/java/com/yunxi/ai/module/auth/PasswordCryptoService.java) |
| 生成核心 | [AiGenerateService.java](backend/src/main/java/com/yunxi/ai/module/generation/AiGenerateService.java) |
| AI 客户端 | [DeepSeekClient.java](backend/src/main/java/com/yunxi/ai/module/generation/provider/DeepSeekClient.java) |
| 文章抓取 | [ArticleContentFetcher.java](backend/src/main/java/com/yunxi/ai/module/generation/ArticleContentFetcher.java) |
| 配置文件 | [application.yml](backend/src/main/resources/application.yml) |
| 依赖清单 | [pom.xml](backend/pom.xml) |

### 前端用户端

| 关注点 | 文件路径 |
|--------|----------|
| 入口 | [main.ts](frontend/src/main.ts) |
| 路由 | [router/index.ts](frontend/src/router/index.ts) |
| 状态管理 | [stores/auth.ts](frontend/src/stores/auth.ts) / [appCache.ts](frontend/src/stores/appCache.ts) / [toolCache.ts](frontend/src/stores/toolCache.ts) |
| HTTP 封装 | [api/http.ts](frontend/src/api/http.ts) |
| SSE 流式 | [api/ai.ts](frontend/src/api/ai.ts) |
| 密码加密 | [utils/passwordCrypto.ts](frontend/src/utils/passwordCrypto.ts) |
| Markdown | [utils/markdown.ts](frontend/src/utils/markdown.ts) |
| 流式渲染 | [utils/remarStreamRenderer.ts](frontend/src/utils/remarStreamRenderer.ts) |
| 构建配置 | [vite.config.ts](frontend/vite.config.ts) |

### 前端管理端

| 关注点 | 文件路径 |
|--------|----------|
| 入口 | [main.ts](frontend-admin/src/main.ts) |
| 路由 | [router/index.ts](frontend-admin/src/router/index.ts) |
| 布局 | [layouts/AdminLayout.vue](frontend-admin/src/layouts/AdminLayout.vue) |
| 状态管理 | [stores/auth.ts](frontend-admin/src/stores/auth.ts) |
| HTTP 封装 | [api/http.ts](frontend-admin/src/api/http.ts) |
| API 函数 | [api/admin.ts](frontend-admin/src/api/admin.ts) |
| 构建配置 | [vite.config.ts](frontend-admin/vite.config.ts) |

### 项目文档

| 文档 | 路径 |
|------|------|
| 后端 README | [backend/README.md](backend/README.md) |
| 用户端 README | [frontend/README.md](frontend/README.md) |
| 管理端 README | [frontend-admin/README.md](frontend-admin/README.md) |
| AI 工具集成开发计划 | [docs/ai-tool-integration-development-plan.md](docs/ai-tool-integration-development-plan.md) |
| 邮箱验证码登录开发计划 | [docs/email-code-login-development-plan.md](docs/email-code-login-development-plan.md) |
| Vue+SpringBoot AI 工具开发指南 | [docs/vue-springboot-ai-tool-development-guide.md](docs/vue-springboot-ai-tool-development-guide.md) |
| RDS 部署说明 | [deploy-package/RDS部署说明.md](deploy-package/RDS部署说明.md) |
| Ubuntu 部署说明 | [deploy-package/UBUNTU_DEPLOY.md](deploy-package/UBUNTU_DEPLOY.md) |
