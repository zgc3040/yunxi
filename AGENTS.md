# YunxiOne — AGENTS 项目上下文文档

## 项目概述

YunxiOne 是一个 AI 陪伴角色平台，用户通过微信 iLink 与 AI 角色对话，支持自定义角色、表情包、主动消息、订阅套餐等功能。

## 技术栈

| 层级 | 技术 | 版本 |
|------|------|------|
| 后端 | Spring Boot + Java 17 | 3.5.15 |
| 用户前端 | Vue 3 + Vite + Element Plus | - |
| 管理后台前端 | Vue 3 + Vite + Element Plus | - |
| 数据库 | MySQL | 8.0+ |
| 缓存 | Redis | - |
| 数据库迁移 | Flyway | 11.x |
| 支付 | 支付宝 + 微信支付 | - |
| AI 模型 | MiMo (小米) | mimo-v2.5-pro |

## 本地开发环境

| 项目 | 值 |
|------|-----|
| Java | JDK 17 (Eclipse Adoptium) |
| JAVA_HOME | `C:\Program Files\Eclipse Adoptium\jdk-17.0.11.9-hotspot` |
| Maven | 包装器 `mvnw.cmd`，无需全局安装 |
| 项目根目录 | `D:\yunxi_one` |
| 后端目录 | `D:\yunxi_one\backend` |
| 用户前端目录 | `D:\yunxi_one\frontend` |
| 管理后台前端目录 | `D:\yunxi_one\admin-frontend` |

### 本地启动命令

```powershell
# 后端（PowerShell）
cd D:\yunxi_one\backend
$env:JAVA_HOME='C:\Program Files\Eclipse Adoptium\jdk-17.0.11.9-hotspot'
$env:Path="$env:JAVA_HOME\bin;$env:Path"
.\mvnw.cmd spring-boot:run

# 用户前端
cd D:\yunxi_one\frontend
npm run dev    # 默认 http://localhost:5173

# 管理后台前端
cd D:\yunxi_one\admin-frontend
npm run dev    # 默认 http://localhost:5174
```

### 测试命令

```powershell
# 后端 JUnit 测试
cd D:\yunxi_one\backend
.\mvnw.cmd test -q

# 后端单个测试类
.\mvnw.cmd test -pl . -Dtest=PromptBuilderTest -q

# 前端 Vitest
cd D:\yunxi_one\frontend
npm test
```

### 构建命令

```powershell
# 后端打包（跳过测试）
cd D:\yunxi_one\backend
.\mvnw.cmd clean package -DskipTests -q

# 前端构建
cd D:\yunxi_one\frontend && npm run build
cd D:\yunxi_one\admin-frontend && npm run build
```

## 生产环境

| 项目 | 值 |
|------|-----|
| 服务器 IP | `47.96.123.150`（阿里云 ECS） |
| SSH 连接 | `ssh root@47.96.123.150`（免密登录已配置） |
| 用户端域名 | `https://niuma.tech` |
| 管理后台域名 | `https://admin.niuma.tech` |
| 后端端口 | `8080` |
| 后端服务 | systemd `yunxi-one`，部署目录 `/opt/yunxi-one` |
| 环境变量 | `/opt/yunxi-one/env`（权限 600，不含在部署包中） |
| Redis | 本地 `127.0.0.1:6379` |
| SSL 证书 | `/etc/nginx/ssl/` |
| CDN | 阿里云 CDN，源站为 ECS Nginx |

### 数据库

**生产数据库**：阿里云 RDS MySQL
- 数据库名：`yunxi_one`
- 连接地址：在服务器 `/opt/yunxi-one/env` 的 `DB_URL` 中配置
- 凭据：在服务器 env 文件中，**禁止出现在代码仓库或部署包中**

**本地数据库**：`jdbc:mysql://localhost:3306/yunxi_one`
- 用户名：`root`
- 密码：在 `application-mysql.yml` 通过环境变量 `DB_PASSWORD` 注入

### 部署流程

详细步骤见 [DEPLOY.md](file:///d:/yunxi_one/DEPLOY.md)

```powershell
# 一键打包 + 上传 + 部署
cd d:\yunxi_one
# 1. 按 DEPLOY.md 第1步打包 deploy-package.tar.gz
# 2. 上传并部署
scp d:\yunxi_one\deploy-package.tar.gz root@47.96.123.150:/opt/yunxi-one/deploy-package.tar.gz ; ssh root@47.96.123.150 "cd /opt/yunxi-one && tar -xzf deploy-package.tar.gz && bash deploy.sh"
```

部署脚本 `deploy.sh` 会自动：
- 替换 JAR 和前端静态文件
- 执行 Flyway 迁移（自动）
- 重启 systemd 服务
- 验证 Nginx 配置并 reload

## 项目结构

```
D:\yunxi_one\
├── AGENTS.md                    # 本文件
├── DEPLOY.md                    # 部署指南
├── loadtest.py                  # 并发压测脚本
├── backend/                     # Spring Boot 后端
│   ├── src/main/java/com/yunxi/one/
│   │   ├── auth/                # 认证、用户、Session
│   │   ├── chat/                # 核心聊天：ChatService, PromptBuilder, MemoryRepository
│   │   ├── role/                # 角色管理：AiRole, RoleService
│   │   ├── subscription/        # 订阅套餐、订单、支付
│   │   ├── payment/             # 支付宝/微信支付
│   │   ├── quota/               # Token 额度、会员管理
│   │   ├── admin/               # 管理后台 API
│   │   ├── bind/                # 微信绑定
│   │   ├── sticker/             # 表情包系统
│   │   ├── platform/            # 公开内容、公告
│   │   ├── model/               # AI 模型客户端
│   │   └── common/              # 工具、拦截器、安全
│   └── src/main/resources/
│       ├── application.yml      # 主配置
│       ├── application-mysql.yml # MySQL + Redis 配置
│       └── sql/migrations/      # Flyway 迁移（V1-V66）
├── frontend/                    # 用户端 Vue 前端
│   ├── src/views/               # 页面组件
│   ├── src/api/                 # API 调用
│   └── src/stores/              # Pinia 状态
├── admin-frontend/              # 管理后台 Vue 前端
│   ├── src/views/admin/         # 管理页面
│   └── src/api/                 # 管理 API
├── deploy/                      # 部署配置
│   ├── deploy.sh                # 服务器部署脚本
│   ├── env.example              # 环境变量模板（不含密钥）
│   ├── yunxi-one.service        # systemd 服务文件
│   └── nginx/                   # Nginx 配置
└── nginx/                       # 限流/DDoS 防护配置
    ├── ddos-zones.conf          # 限流 zone 定义
    └── ddos-server.conf         # 服务端限流规则
```

## 核心业务逻辑

### 聊天流程

1. 用户在微信发消息 → iLink 轮询拉取
2. `ChatService.chat()` → 权限检查、额度扣减
3. `PromptBuilder.build()` → 组装系统提示词 + 长期记忆 + 对话历史 + 用户消息
4. `OpenAiCompatibleModelClient.chat()` → 调用 MiMo API
5. `ReplyFormatter.cleanReply()` → 清理、截断回复
6. `ChatAsyncService.afterConversation()` → 异步：存记忆、记日志、计费

### 长期记忆

- 存储：`chat_memory` 表（MySQL），含 `embedding_json` 向量
- 召回：`MemoryRepository.recall()`，从最近 50 条中按余弦相似度取 top 10
- 全局限流参数：`maxPromptChars` 控制总提示词长度

### 对话上下文

- 存储：Redis `chat:ctx:u:{userId}:r:{roleId}`
- 轮数限制：套餐 `context_turns` > 全局 `maxContextTurns` > yml 默认 40
- 过期时间：720 小时（30 天）
- 每条消息截断：1200 字符

### 限流策略（双层防护）

**Nginx 层**（第一层，拦截 DDoS）：
- 通用 API：30 req/s/IP
- 登录/验证码：5 req/s/IP
- 支付回调：50 req/s/IP

**Java 层**（第二层，按身份精细限流）：
- 未登录 IP：300/min
- 公开接口：60/min/IP
- 普通用户：480/min
- VIP 会员：960/min（有套餐 context_turns 的用户）
- 管理员登录：10次/10分钟

### 订阅套餐

- 套餐表：`membership_plan`（含 `quota_tokens`, `context_turns`, `allowed_features`）
- 购买后额度叠加到现有余额
- 会员到期后额度重置为免费额度（`MembershipExpiryResetScheduler` 每小时检查）

## Flyway 迁移

- 位置：`backend/src/main/resources/sql/migrations/`
- 当前最新：**V68**
- 重要迁移：
  - V1：初始化表结构
  - V10-V11：套餐表和种子数据
  - V42-V47：表情包系统
  - V60：sticker_enabled 默认值改为 0
  - V61：chat_memory、chat_conversation_log、chat_token_bill 表 + replyMaxChars 初始种子
  - V62：seed maxPromptChars=20000 和 maxContextTurns=40 到 platform_config
  - V63：membership_plan 加 context_turns 列
  - V64：会员额度到期追踪
  - V65：删除 membership_expire_at 冗余列
  - V66：重命名订阅套餐
  - V67：replyMaxChars 默认值从 20 更新为 200
  - V68：修复套餐标签数据丢失，保护 left_label/right_label 不被覆盖

## 平台配置（platform_config 表）

后台可通过「内容配置」页面动态修改，修改后**立即生效**，无需重启：

| group_key | config_key | 说明 | 默认值 |
|-----------|-----------|------|--------|
| chat | maxPromptChars | 最大提示词字符数 | 20000 |
| chat | maxContextTurns | 最大对话轮数 | 40 |
| chat | replyMaxChars | 回复最大字符数 | 200 |
| chat | globalPromptTemplate | 全局提示词模板 | - |
| chat | guestAllowedFeatures | 未登录用户功能 | text |
| membership | freeTrialQuota | 免费试用额度 | 20 |
| membership | monthlyQuotaRefreshEnabled | 月度刷新开关 | false |
| membership | monthlyQuotaRefreshAmount | 月度刷新额度 | 50000 |
| activeMessage | enabled | 主动消息开关 | true |
| activeMessage | inactivityMinutes | 不活跃触发分钟 | 360 |
| content | purchaseNotice | 购买须知 | - |
| content | customerService* | 客服配置 | - |

## 环境变量（服务器 /opt/yunxi-one/env）

```bash
SERVER_PORT=8080
DB_URL=jdbc:mysql://<RDS地址>:3306/yunxi_one
DB_USERNAME=<用户名>
DB_PASSWORD=<密码>
REDIS_HOST=127.0.0.1
REDIS_PORT=6379
ADMIN_USERNAME=admin
ADMIN_PASSWORD=<管理员密码>
CORS_ALLOWED_ORIGINS=https://niuma.tech,https://admin.niuma.tech
PAYMENT_FRONTEND_ORIGIN=https://niuma.tech
AI_MODEL_BASE_URL=https://api.xiaomimimo.com
AI_MODEL_API_KEY=<API密钥>
AI_MODEL_DEFAULT_MODEL=mimo-v2.5-pro
SMS_PROVIDER=aliyun
APP_TIMEZONE=Asia/Shanghai
```

**安全规则**：env 文件仅存于服务器，权限 600，禁止出现在代码仓库或部署包中。

## 压测脚本

```bash
# 50 并发，30 秒
python loadtest.py 50 30

# 默认 50 并发，30 秒
python loadtest.py
```

目标：`https://niuma.tech`，覆盖 30 个接口（15 公开 + 15 需认证）。

## Git 提交规范

### 远程仓库

| 项目 | 值 |
|------|-----|
| 远程地址 | `git@github.com:zgc3040/yunxi.git` |
| 默认分支 | `master` |
| 用户名 | `zgc3040` |
| 邮箱 | `zsb3040338722@gmail.com` |

### 自动提交规则

**每次完成重大代码修改后，必须自动提交并推送到远程仓库。** 具体包括：

- 新增/修改 Flyway 迁移脚本
- 修改核心业务逻辑（ChatService、PromptBuilder、MembershipService 等）
- 前端重要页面修改（AdminHome、UsersPage、ChatMonitorPage 等）
- 新增依赖（package.json / pom.xml 变更）
- Bug 修复
- 配置变更（application.yml、nginx、systemd 等）

### 提交消息格式

采用 [Conventional Commits](https://www.conventionalcommits.org/) 风格：

```
<type>: <简短描述>

<可选的详细说明>
```

**type 类型：**

| type | 说明 | 示例 |
|------|------|------|
| `feat` | 新功能 | `feat: 新增智能截断回复` |
| `fix` | Bug 修复 | `fix: 修复会员套餐回显问题` |
| `refactor` | 重构（不改功能） | `refactor: 拆分 ChatService` |
| `chore` | 构建/工具/依赖变更 | `chore: 升级 echarts 到 v6` |
| `docs` | 文档变更 | `docs: 更新 AGENTS.md` |
| `style` | 样式调整 | `style: 优化监控页布局` |
| `test` | 测试相关 | `test: 新增 ReplyFormatter 测试` |

### 提交流程

1. `git add -A` 暂存所有变更
2. `git commit -m "type: 描述"` 提交
3. `git push` 推送到远程

## 注意事项

1. **Flyway 迁移自动执行**：部署时 Spring Boot 启动会自动执行新的迁移脚本，无需手动操作
2. **生产 env 不覆盖**：`deploy.sh` 不会覆盖已有的 `/opt/yunxi-one/env`
3. **SSL 证书不覆盖**：证书在 `/etc/nginx/ssl/`，部署脚本不触及
4. **CDN 缓存**：更新前端后需在 CDN 控制台清理 `/` 和 `/index.html` 的缓存
5. **deploy-staging 不得用于生产测试**：它引用生产域名，压测请用独立环境
