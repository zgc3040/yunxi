# Vue3 + Spring Boot AI 工具项目开发文档

## 1. 项目目标

本项目用于开发一个类似“AI 文案工具 / 自媒体 AI 助手”的移动端 H5 应用，核心能力包括：

- 文章自动改写
- AI 去重 / 降重
- 文案改写
- 链接内容改写
- 多文融合
- 生成历史记录
- 用户登录、会员、次数限制
- 后台模板、用户、订单、生成记录管理

推荐采用前后端分离模式：

```text
移动端浏览器 / 微信内 H5
        |
        | HTTPS
        v
Vue3 + Vite + Vant 前端
        |
        | REST API / SSE
        v
Spring Boot 后端
        |
        +-- MySQL: 用户、模板、订单、生成记录
        +-- Redis: 登录态、限流、次数缓存
        +-- AI Provider: OpenAI / 通义千问 / 智谱 / DeepSeek 等
        +-- OSS: 图片、导入文件、导出文件
```

## 2. 技术选型

### 2.1 前端

推荐技术：

- Vue 3
- Vite
- TypeScript
- Vue Router
- Pinia
- Vant 移动端组件库
- Axios
- Tailwind CSS，可选

推荐目录：

```text
frontend/
  src/
    api/
      auth.ts
      ai.ts
      template.ts
      history.ts
      user.ts
    assets/
    components/
      AppTabbar.vue
      AiToolCard.vue
      GeneratePanel.vue
      HistoryItem.vue
      AuthLogo.vue
      AuthCaptchaInput.vue
      AgreementCheckbox.vue
      TemplateCategorySection.vue
      TemplateToolCard.vue
      ProfileVipCard.vue
      ProfileActionGrid.vue
    layouts/
      MobileLayout.vue
    router/
      index.ts
    stores/
      auth.ts
      user.ts
    views/
      HomeView.vue
      TemplateView.vue
      GenerateView.vue
      HistoryView.vue
      ProfileView.vue
      LoginView.vue
      RegisterView.vue
      ForgotPasswordView.vue
      PrivacyView.vue
      TermsView.vue
    App.vue
    main.ts
```

### 2.2 后端

推荐技术：

- Spring Boot 3.x + Java 17 或 Java 21，生产新项目推荐
- 当前本机环境是 Java 8，先用 Spring Boot 2.7.x 落地开发，后续升级 JDK 17 后再切换 Spring Boot 3
- Spring Web
- Spring Security
- MyBatis-Plus 或 Spring Data JPA
- MySQL 5.7+ / MySQL 8，当前建表脚本兼容本机 MySQL 5.5
- Redis
- Sa-Token 或 JWT
- Lombok
- Hutool，可选
- Knife4j / Springdoc OpenAPI

推荐目录：

```text
backend/
  src/main/java/com/example/yunxi/
    common/
      api/
      config/
      exception/
      security/
      util/
    module/
      auth/
      user/
      ai/
      template/
      history/
      order/
      admin/
    YunxiApplication.java
  src/main/resources/
    application.yml
    mapper/
```

## 3. 核心功能拆分

### 3.1 前台用户端

首页：

- 顶部 Banner
- 教程入口
- 文章库、链接改写、文案改写入口
- 文案工具分组
- 生成记录入口
- 底部 Tabbar：首页、模板、历史、我的

AI 生成页：

- 选择工具类型
- 输入标题、原文、链接或关键词
- 选择语气、平台、字数、风格
- 点击生成
- 展示生成中状态
- 支持复制结果
- 支持保存历史

登录页：

- 使用用户名 + 密码登录
- 使用图形验证码防止暴力尝试
- 勾选《隐私政策》和《服务协议》后才允许提交
- 提供“忘记密码”和“注册账号”入口
- 其他登录方式可以保留 UI 位，但 MVP 阶段先不接入手机号、微信登录

模板页：

- 顶部搜索框
- 按业务场景分组展示模板
- 新媒体运营：小红书创作、广告创意、今日头条创作、公众号文案、知乎问答、团购话术、朋友圈文案、无人直播话术、微博创作、快手文案创作、抖音文案创作、闲鱼卖货文案
- 短视频创作：短视频脚本、直播间话术
- 模板卡片点击后进入对应生成页
- 支持关键词搜索模板

历史页：

- 生成记录列表
- 查看详情
- 复制结果
- 删除记录

我的：

- 顶部用户信息，未登录时展示默认头像和“未登录”
- 会员充值卡片，展示“充值会员 / 玩转改写，乐趣翻倍 / 去开通”
- 代理入口卡片，展示“加入代理 / 让每一次分享都变成收入 / 查看”
- 快捷入口：联系客服、个人设置、意见反馈
- 会员状态、剩余次数、订单记录、退出登录

### 3.2 后台管理端

后台可以后置开发，初期可先用接口和数据库手动维护。

建议后台功能：

- 用户管理
- AI 工具模板管理
- Prompt 模板管理
- 生成记录查询
- 订单管理
- 会员套餐管理
- 系统配置管理
- AI 调用日志管理

## 4. 数据库设计

### 4.1 用户表 `sys_user`

```sql
CREATE TABLE sys_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(50) NOT NULL COMMENT '登录用户名',
  mobile VARCHAR(20) NULL COMMENT '手机号，后续可选绑定',
  open_id VARCHAR(100) NULL COMMENT '微信 openId，后续可选绑定',
  nickname VARCHAR(50) NULL COMMENT '昵称，默认可等于用户名',
  avatar_url VARCHAR(500) NULL,
  password_hash VARCHAR(255) NOT NULL,
  member_level VARCHAR(30) NOT NULL DEFAULT 'FREE',
  member_expire_time DATETIME NULL,
  total_generate_count INT NOT NULL DEFAULT 0,
  remain_generate_count INT NOT NULL DEFAULT 0,
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1正常 0禁用',
  last_login_at DATETIME NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NULL DEFAULT NULL,
  UNIQUE KEY uk_username (username),
  UNIQUE KEY uk_mobile (mobile),
  UNIQUE KEY uk_open_id (open_id)
);
```

MVP 阶段只使用 `username + password_hash` 完成登录和注册。`mobile`、`open_id` 先保留字段，后续再接入手机号绑定或微信登录。

### 4.2 AI 工具表 `ai_tool`

```sql
CREATE TABLE ai_tool (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  code VARCHAR(50) NOT NULL COMMENT '工具编码，如 ARTICLE_REWRITE',
  name VARCHAR(50) NOT NULL COMMENT '工具名称',
  description VARCHAR(255) NULL,
  icon VARCHAR(255) NULL,
  category VARCHAR(50) NOT NULL,
  input_schema TEXT NULL COMMENT '前端动态表单配置，保存 JSON 字符串',
  prompt_template TEXT NOT NULL COMMENT '提示词模板',
  sort_order INT NOT NULL DEFAULT 0,
  enabled TINYINT NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NULL DEFAULT NULL,
  UNIQUE KEY uk_code (code)
);
```

### 4.3 AI 工具分类表 `ai_tool_category`

模板页是按分类分区展示，不建议只在前端写死。分类应放数据库，方便后台调整排序和上下架。

```sql
CREATE TABLE ai_tool_category (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  code VARCHAR(50) NOT NULL COMMENT '分类编码，如 NEW_MEDIA',
  name VARCHAR(50) NOT NULL COMMENT '分类名称，如 新媒体运营',
  description VARCHAR(255) NULL,
  sort_order INT NOT NULL DEFAULT 0,
  enabled TINYINT NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NULL DEFAULT NULL,
  UNIQUE KEY uk_code (code)
);
```

建议初始分类：

```text
NEW_MEDIA: 新媒体运营
SHORT_VIDEO: 短视频创作
ECOMMERCE: 电商卖货
LIVE_STREAM: 直播话术
PRIVATE_DOMAIN: 私域运营
```

`ai_tool.category` 字段保存分类编码，例如 `NEW_MEDIA`。

### 4.4 生成记录表 `ai_generation_record`

```sql
CREATE TABLE ai_generation_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  tool_code VARCHAR(50) NOT NULL,
  title VARCHAR(100) NULL,
  input_content MEDIUMTEXT NOT NULL,
  prompt_content MEDIUMTEXT NOT NULL,
  output_content MEDIUMTEXT NULL,
  model_name VARCHAR(100) NULL,
  token_usage INT NOT NULL DEFAULT 0,
  status VARCHAR(30) NOT NULL COMMENT 'PENDING/SUCCESS/FAILED',
  error_message VARCHAR(1000) NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NULL DEFAULT NULL,
  INDEX idx_user_created (user_id, created_at),
  INDEX idx_tool_code (tool_code)
);
```

### 4.5 会员套餐表 `member_package`

```sql
CREATE TABLE member_package (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255) NULL,
  price DECIMAL(10, 2) NOT NULL,
  original_price DECIMAL(10, 2) NULL,
  generate_count INT NOT NULL DEFAULT 0 COMMENT '套餐包含生成次数，-1表示不限次数',
  valid_days INT NOT NULL DEFAULT 30,
  badge_text VARCHAR(50) NULL,
  sort_order INT NOT NULL DEFAULT 0,
  enabled TINYINT NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NULL DEFAULT NULL
);
```

### 4.6 订单表 `member_order`

```sql
CREATE TABLE member_order (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  order_no VARCHAR(64) NOT NULL,
  package_name VARCHAR(100) NOT NULL,
  amount DECIMAL(10, 2) NOT NULL,
  pay_channel VARCHAR(30) NOT NULL,
  pay_status VARCHAR(30) NOT NULL COMMENT 'PENDING/PAID/CLOSED/REFUNDED',
  paid_at DATETIME NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NULL DEFAULT NULL,
  UNIQUE KEY uk_order_no (order_no),
  INDEX idx_user_id (user_id)
);
```

### 4.7 个人中心菜单配置表 `profile_menu`

个人中心里的“联系客服、个人设置、意见反馈”等入口可以配置化，后期增减入口不用发版前端。

```sql
CREATE TABLE profile_menu (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  code VARCHAR(50) NOT NULL,
  name VARCHAR(50) NOT NULL,
  icon VARCHAR(255) NULL,
  action_type VARCHAR(30) NOT NULL COMMENT 'ROUTE/LINK/CUSTOMER_SERVICE',
  action_value VARCHAR(500) NULL,
  sort_order INT NOT NULL DEFAULT 0,
  enabled TINYINT NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NULL DEFAULT NULL,
  UNIQUE KEY uk_code (code)
);
```

## 5. 后端接口设计

接口统一返回格式：

```json
{
  "code": 0,
  "message": "success",
  "data": {}
}
```

### 5.1 获取图形验证码

登录和注册都使用图形验证码，验证码文本不返回给前端，只返回 `captchaId` 和图片。

```http
GET /api/auth/captcha
```

返回：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "captchaId": "b7a9f0c1",
    "imageBase64": "data:image/png;base64,..."
  }
}
```

后端处理建议：

```text
1. 生成 4 位图形验证码
2. 将 captchaId -> captchaCode 保存到 Redis
3. 过期时间设置为 3 到 5 分钟
4. 登录或注册校验成功后删除该验证码
```

当前开发环境暂时没有 Redis，代码里已经通过 `CaptchaStore` 抽象隔离存储实现，先使用 `InMemoryCaptchaStore` 跑通流程。后续安装 Redis 后新增 Redis 实现即可，不需要改 Controller 或前端接口。

### 5.2 用户名登录接口

```http
POST /api/auth/login
Content-Type: application/json

{
  "username": "zhangsan",
  "password": "abc123456",
  "captchaId": "b7a9f0c1",
  "captchaCode": "TRIL"
}
```

返回：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "token": "jwt-token",
    "user": {
      "id": 1,
      "nickname": "用户",
      "username": "zhangsan",
      "memberLevel": "FREE",
      "remainGenerateCount": 10
    }
  }
}
```

登录校验顺序：

```text
1. 校验协议勾选由前端完成
2. 校验图形验证码
3. 根据 username 查询用户
4. 使用 BCrypt 校验密码
5. 检查用户状态
6. 生成 token
7. 更新 last_login_at
```

### 5.3 用户名注册接口

MVP 阶段注册不使用手机号，不使用短信验证码。

```http
POST /api/auth/register
Content-Type: application/json

{
  "username": "zhangsan",
  "captchaId": "b7a9f0c1",
  "captchaCode": "yCm",
  "password": "abc123456",
  "confirmPassword": "abc123456"
}
```

返回：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "token": "jwt-token",
    "user": {
      "id": 1,
      "username": "zhangsan",
      "nickname": "zhangsan",
      "memberLevel": "FREE",
      "remainGenerateCount": 10
    }
  }
}
```

注册校验规则：

```text
username: 4 到 20 位，只允许字母、数字、下划线
password: 8 到 16 位，必须包含字母和数字
confirmPassword: 必须和 password 一致
captchaCode: 忽略大小写校验
agreementAccepted: 前端必须勾选协议后才允许提交
```

### 5.4 退出登录接口

```http
POST /api/auth/logout
Authorization: Bearer <token>
```

### 5.5 获取首页工具

首页工具列表允许游客访问，不要求登录。用户点击工具时，前端再判断是否已登录；未登录则跳转登录页。

```http
GET /api/ai/tools
```

返回：

```json
{
  "code": 0,
  "message": "success",
  "data": [
    {
      "code": "ARTICLE_REWRITE",
      "name": "文章改写",
      "description": "输入文章，一键改写",
      "category": "rewrite",
      "icon": "article",
      "inputSchema": [
        {
          "field": "content",
          "label": "原文内容",
          "type": "textarea",
          "required": true
        },
        {
          "field": "style",
          "label": "改写风格",
          "type": "select",
          "options": ["正式", "口语", "小红书", "公众号"]
        }
      ]
    }
  ]
}
```

### 5.6 获取工具详情

工具详情允许游客访问，用于生成页渲染动态表单。真正提交生成时才要求登录。

```http
GET /api/ai/tools/{toolCode}
```

返回：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "code": "ARTICLE_REWRITE",
    "name": "文章改写",
    "description": "输入文章，一键改写",
    "category": "rewrite",
    "icon": "article",
    "inputSchema": [
      {
        "field": "content",
        "label": "原文内容",
        "type": "textarea",
        "required": true
      },
      {
        "field": "style",
        "label": "改写风格",
        "type": "select",
        "options": ["正式", "口语", "小红书", "公众号"]
      }
    ]
  }
}
```

### 5.7 获取模板页分组工具

模板页建议一次性返回“分类 + 分类下工具”，前端直接按分类渲染。
模板页允许游客浏览，不要求登录。

```http
GET /api/templates/groups?keyword=
```

返回：

```json
{
  "code": 0,
  "message": "success",
  "data": [
    {
      "categoryCode": "NEW_MEDIA",
      "categoryName": "新媒体运营",
      "tools": [
        {
          "code": "XIAOHONGSHU_CREATE",
          "name": "小红书创作",
          "description": "专业基于小红书风格生成文案",
          "icon": "/icons/xiaohongshu.png"
        },
        {
          "code": "AD_CREATIVE",
          "name": "广告创意",
          "description": "输入想写的创意，一键生成广告文案",
          "icon": "/icons/ad.png"
        }
      ]
    },
    {
      "categoryCode": "SHORT_VIDEO",
      "categoryName": "短视频创作",
      "tools": [
        {
          "code": "SHORT_VIDEO_SCRIPT",
          "name": "短视频脚本",
          "description": "帮你进行短视频脚本创作",
          "icon": "/icons/video-script.png"
        }
      ]
    }
  ]
}
```

### 5.8 获取模板详情

模板详情允许游客查看，用于展示工具说明和表单配置。真正提交生成时才要求登录。

```http
GET /api/templates/{toolCode}
```

返回：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "code": "XIAOHONGSHU_CREATE",
    "name": "小红书创作",
    "description": "专业基于小红书风格生成文案",
    "category": "NEW_MEDIA",
    "inputSchema": [
      {
        "field": "topic",
        "label": "创作主题",
        "type": "textarea",
        "required": true,
        "placeholder": "请输入你想创作的小红书主题"
      },
      {
        "field": "style",
        "label": "文案风格",
        "type": "select",
        "options": ["种草", "测评", "干货", "避坑"]
      }
    ]
  }
}
```

### 5.9 普通生成接口

适合短文本，后端一次性返回结果。

```http
POST /api/ai/generate
Authorization: Bearer <token>
Content-Type: application/json

{
  "toolCode": "ARTICLE_REWRITE",
  "input": {
    "content": "这里是原文",
    "style": "公众号",
    "wordCount": 800
  }
}
```

返回：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "recordId": 10001,
    "content": "这里是生成后的内容"
  }
}
```

### 5.10 流式生成接口

适合长文本，让用户看到内容逐字生成。

```http
GET /api/ai/generate/stream?toolCode=ARTICLE_REWRITE&recordId=10001
Authorization: Bearer <token>
Accept: text/event-stream
```

SSE 返回示例：

```text
event: message
data: {"delta":"这是"}

event: message
data: {"delta":"生成内容"}

event: done
data: {"recordId":10001}
```

### 5.11 历史记录

```http
GET /api/history?page=1&pageSize=20
Authorization: Bearer <token>
```

```http
GET /api/history/{id}
Authorization: Bearer <token>
```

```http
DELETE /api/history/{id}
Authorization: Bearer <token>
```

### 5.12 用户信息

```http
GET /api/user/profile
Authorization: Bearer <token>
```

返回：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "id": 1,
    "nickname": "用户",
    "avatarUrl": "",
    "memberLevel": "FREE",
    "memberExpireTime": null,
    "remainGenerateCount": 10
  }
}
```

### 5.13 个人中心首页信息

这个接口用于还原截图里的“个人中心”页面，前端进入我的页面时一次性获取用户信息、会员卡片、代理卡片和快捷入口。
该接口允许不带 token 访问；未登录时返回 `loggedIn: false`、默认头像和“未登录”。

```http
GET /api/user/center
```

返回：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "user": {
      "id": null,
      "nickname": "未登录",
      "avatarUrl": "",
      "loggedIn": false,
      "memberLevel": "FREE",
      "remainGenerateCount": 0
    },
    "vipCard": {
      "title": "充值会员",
      "subtitle": "玩转改写，乐趣翻倍",
      "buttonText": "去开通",
      "targetUrl": "/member"
    },
    "agentCard": {
      "title": "加入代理",
      "subtitle": "让每一次分享都变成收入",
      "buttonText": "查看",
      "targetUrl": "/agent"
    },
    "menus": [
      {
        "code": "CUSTOMER_SERVICE",
        "name": "联系客服",
        "icon": "/icons/customer-service.png",
        "actionType": "CUSTOMER_SERVICE",
        "actionValue": ""
      },
      {
        "code": "SETTINGS",
        "name": "个人设置",
        "icon": "/icons/settings.png",
        "actionType": "ROUTE",
        "actionValue": "/settings"
      },
      {
        "code": "FEEDBACK",
        "name": "意见反馈",
        "icon": "/icons/feedback.png",
        "actionType": "ROUTE",
        "actionValue": "/feedback"
      }
    ]
  }
}
```

### 5.14 会员套餐列表

```http
GET /api/member/packages
Authorization: Bearer <token>
```

返回：

```json
{
  "code": 0,
  "message": "success",
  "data": [
    {
      "id": 1,
      "name": "月度会员",
      "description": "适合轻度创作",
      "price": 29.9,
      "generateCount": 300,
      "validDays": 30
    }
  ]
}
```

## 6. 后端模块设计

### 6.1 Controller 层

示例：

```java
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiGenerateController {

    private final AiGenerateService aiGenerateService;

    @PostMapping("/generate")
    public ApiResult<GenerateResponse> generate(@RequestBody GenerateRequest request) {
        return ApiResult.ok(aiGenerateService.generate(request));
    }
}
```

### 6.2 Service 层

核心生成流程：

```text
1. 校验用户是否登录
2. 校验工具是否存在、是否启用
3. 校验用户剩余次数或会员权限
4. 根据 toolCode 读取 prompt_template
5. 将用户输入填充到 prompt
6. 创建生成记录，状态为 PENDING
7. 调用 AI 模型
8. 保存生成结果，状态为 SUCCESS
9. 扣减用户次数
10. 返回生成内容
```

### 6.3 AI Provider 抽象

不要把某一家模型的 SDK 直接写死在业务代码里，建议抽象：

```java
public interface AiProvider {
    String chat(String prompt);

    Flux<String> streamChat(String prompt);
}
```

然后实现不同供应商：

```text
OpenAiProvider
QwenProvider
DeepSeekProvider
ZhipuProvider
```

这样以后换模型时，只需要改配置或替换实现。

### 6.4 Prompt 模板示例

文章改写：

```text
你是一名专业的新媒体编辑，请将下面的文章改写为适合{platform}平台发布的内容。

要求：
1. 保留原文核心观点
2. 避免大段重复表达
3. 语言风格为：{style}
4. 字数控制在：{wordCount}字左右
5. 输出完整文章，不要解释你的改写过程

原文：
{content}
```

多文融合：

```text
你是一名资深内容策划，请将以下多篇文章融合成一篇新的原创文章。

要求：
1. 提炼多篇文章的共同主题
2. 合并重复信息
3. 调整结构，让文章逻辑更顺畅
4. 不要直接拼接原文
5. 输出标题和正文

文章内容：
{contents}
```

链接改写：

```text
你是一名自媒体编辑。请根据下面从链接中提取出的正文内容进行改写。

要求：
1. 不能编造原文没有的信息
2. 保留事实和关键数据
3. 适合{platform}平台发布
4. 输出标题和正文

正文：
{content}
```

## 7. 前端页面设计

### 7.1 路由设计

```ts
export const routes = [
  { path: '/', redirect: '/home' },
  { path: '/home', component: () => import('@/views/HomeView.vue'), meta: { public: true } },
  { path: '/templates', component: () => import('@/views/TemplateView.vue'), meta: { public: true } },
  { path: '/generate/:toolCode', component: () => import('@/views/GenerateView.vue'), meta: { requiresAuth: true } },
  { path: '/history', component: () => import('@/views/HistoryView.vue'), meta: { requiresAuth: true } },
  { path: '/history/:id', component: () => import('@/views/HistoryDetailView.vue'), meta: { requiresAuth: true } },
  { path: '/profile', component: () => import('@/views/ProfileView.vue'), meta: { public: true } },
  { path: '/login', component: () => import('@/views/LoginView.vue'), meta: { public: true } },
  { path: '/register', component: () => import('@/views/RegisterView.vue'), meta: { public: true } },
  { path: '/forgot-password', component: () => import('@/views/ForgotPasswordView.vue'), meta: { public: true } },
  { path: '/privacy', component: () => import('@/views/PrivacyView.vue'), meta: { public: true } },
  { path: '/terms', component: () => import('@/views/TermsView.vue'), meta: { public: true } }
];
```

访问规则：

```text
用户进入网站 -> 直接进入 /home
游客可以浏览首页、模板页、个人中心未登录态
游客点击首页工具或模板工具 -> 跳转 /login?redirect=/generate/{toolCode}
登录成功 -> 返回 redirect 指向的工具生成页
游客点击历史 -> 跳转 /login?redirect=/history
游客点击我的 -> 不强制登录，展示未登录状态
```

路由守卫示例：

```ts
router.beforeEach((to) => {
  const token = localStorage.getItem('token');
  if (to.meta.requiresAuth && !token) {
    return {
      path: '/login',
      query: { redirect: to.fullPath }
    };
  }
});
```

点击工具跳转示例：

```ts
function openTool(toolCode: string) {
  const target = `/generate/${toolCode}`;
  const token = localStorage.getItem('token');
  if (!token) {
    router.push({
      path: '/login',
      query: { redirect: target }
    });
    return;
  }
  router.push(target);
}
```

### 7.2 登录页结构

参考截图，但 MVP 阶段把“手机号”输入改成“用户名”输入。

页面结构：

```text
LoginView
  PageTitle: 登录
  AuthLogo
  UsernameInput: 请输入用户名
  CaptchaInput: 请输入图形验证码 + 图形验证码图片
  PasswordInput: 请输入密码 + 忘记密码
  TextActions
    注册账号
  SubmitButton: 登录
  AgreementCheckbox
    我已阅读并同意《隐私政策》和《服务协议》
  OtherLoginMethods
    手机号图标: MVP 阶段禁用或隐藏
    微信图标: MVP 阶段禁用或隐藏
```

表单字段：

```ts
export interface LoginForm {
  username: string;
  password: string;
  captchaId: string;
  captchaCode: string;
  agreementAccepted: boolean;
}
```

交互规则：

- 页面加载时请求 `/api/auth/captcha`
- 点击验证码图片重新请求验证码
- 未勾选协议时，点击登录提示“请先阅读并同意协议”
- 用户名为空、密码为空、验证码为空时不允许提交
- 登录成功后保存 token，并优先跳转到 `redirect` 参数；没有 `redirect` 时跳转 `/home`
- “注册账号”跳转 `/register`
- “忘记密码”跳转 `/forgot-password`
- 其他登录方式暂时不接入，避免手机号、微信能力拖慢 MVP

### 7.3 注册页结构

参考截图，但注册表单改为用户名注册，不使用手机号，不使用短信验证码。

页面结构：

```text
RegisterView
  TopBar
    BackButton
    Title: 注册
  UsernameInput: 请输入用户名
  CaptchaInput: 请输入图形验证码 + 图形验证码图片
  PasswordInput: 请输入密码，数字+字母组合8-16位
  ConfirmPasswordInput: 请再次输入密码
  SubmitButton: 注册
  AgreementCheckbox
    我已阅读并同意《隐私政策》和《服务协议》
  LoginLink: 已有账号？去登陆
```

表单字段：

```ts
export interface RegisterForm {
  username: string;
  captchaId: string;
  captchaCode: string;
  password: string;
  confirmPassword: string;
  agreementAccepted: boolean;
}
```

前端校验：

- 用户名 4 到 20 位，只允许字母、数字、下划线
- 密码 8 到 16 位，必须同时包含字母和数字
- 两次密码必须一致
- 必须输入图形验证码
- 必须勾选协议

提交成功后：

```text
1. 保存后端返回 token
2. 拉取 /api/user/profile 或直接使用返回用户信息
3. 跳转到 /profile 或 /home
```

### 7.4 首页结构

首页组件建议：

```text
HomeView
  Banner
  TutorialBanner
  ToolEntryGrid
  CopywritingToolTabs
  RecentHistory
  AppTabbar
```

移动端 UI 建议：

- 页面宽度按 375px 设计，适配到 430px
- 卡片圆角 8px 到 12px
- 底部 Tabbar 固定
- 主按钮用高对比色
- 生成按钮需要 loading 状态
- 输入框底部显示字数
- 长文本结果页提供复制按钮

### 7.5 生成页交互

```text
进入生成页
  |
读取 toolCode
  |
请求 /api/ai/tools/{toolCode}
  |
根据 inputSchema 动态渲染表单
  |
用户填写内容
  |
点击生成
  |
前端校验必填项
  |
请求 /api/ai/generate 或 /api/ai/generate/stream
  |
展示结果
  |
允许复制、重新生成、保存
```

### 7.6 模板页结构

参考截图，模板页是深色移动端工具列表，不是传统表格页面。

页面结构：

```text
TemplateView
  PageTitle: 模板
  SearchBar: 请输入关键词搜索
  TemplateCategorySection: 新媒体运营
    TemplateToolCard: 小红书创作
    TemplateToolCard: 广告创意
    TemplateToolCard: 今日头条创作
    TemplateToolCard: 公众号文案
    TemplateToolCard: 知乎问答
    TemplateToolCard: 团购话术
    TemplateToolCard: 朋友圈文案
    TemplateToolCard: 无人直播话术
    TemplateToolCard: 微博创作
    TemplateToolCard: 快手文案创作
    TemplateToolCard: 抖音文案创作
    TemplateToolCard: 闲鱼卖货文案
  TemplateCategorySection: 短视频创作
    TemplateToolCard: 短视频脚本
    TemplateToolCard: 直播间话术
  AppTabbar
```

布局建议：

- 页面背景使用深色，例如 `#1f1f1f`
- 顶部搜索区域固定在内容顶部，圆角胶囊输入框
- 模板分类标题使用较大的手写感或轻量字体，颜色偏浅
- 工具卡片使用两列网格，间距 12px
- 卡片背景使用 `#111111` 或 `#121212`
- 卡片左侧为平台图标，右侧为名称和描述
- 描述最多一行，超出省略
- 点击卡片跳转 `/generate/{toolCode}`
- 搜索时调用 `/api/templates/groups?keyword=xxx`，保留分类分组

模板页初始数据建议：

```text
新媒体运营
  - 小红书创作: 专业基于小红书风格生成文案
  - 广告创意: 输入想写的创意生成广告文案
  - 今日头条创作: 根据主题创作头条内容
  - 公众号文案: 一键生成公众号文章
  - 知乎问答: 知乎风格问答创作神器
  - 团购话术: 根据要求生成团购销售话术
  - 朋友圈文案: 输入关键词生成朋友圈文案
  - 无人直播话术: 根据产品生成直播间循环话术
  - 微博创作: 微博内容创作助手
  - 快手文案创作: 快手短视频文案创作
  - 抖音文案创作: 抖音短视频文案创作
  - 闲鱼卖货文案: 闲鱼商品卖点文案

短视频创作
  - 短视频脚本: 帮你进行短视频脚本创作
  - 直播间话术: 帮你整理直播间互动话术
```

前端类型定义：

```ts
export interface TemplateTool {
  code: string;
  name: string;
  description: string;
  icon: string;
}

export interface TemplateGroup {
  categoryCode: string;
  categoryName: string;
  tools: TemplateTool[];
}
```

### 7.7 我的页面结构

参考截图，“我的”页面以个人中心为主，不建议做成普通列表页。

页面结构：

```text
ProfileView
  ProfileHeader
    Avatar
    Nickname: 未登录 / 用户昵称
  ProfileVipCard
    充值会员
    玩转改写，乐趣翻倍
    去开通
  ProfileAgentCard
    加入代理
    让每一次分享都变成收入
    查看
  ProfileActionGrid
    联系客服
    个人设置
    意见反馈
  AppTabbar
```

布局建议：

- 顶部使用蓝色渐变背景，承接截图里的个人中心视觉
- 未登录时头像使用默认灰色头像，昵称显示“未登录”
- 点击头像或昵称进入登录页
- 会员卡片和代理卡片使用金色渐变，按钮放右侧
- 快捷入口使用三等分网格，每项包含图标和文字
- 页面底部保留 Tabbar，“我的”高亮
- 进入页面时请求 `/api/user/center`，不要只读本地缓存

交互规则：

```text
点击未登录头像 -> /login
点击去开通 -> /member
点击查看代理 -> /agent
点击联系客服 -> 打开客服弹窗 / 微信客服链接
点击个人设置 -> /settings
点击意见反馈 -> /feedback
```

前端类型定义：

```ts
export interface UserCenter {
  user: {
    id?: number;
    nickname: string;
    avatarUrl: string;
    loggedIn: boolean;
    memberLevel: string;
    remainGenerateCount: number;
  };
  vipCard: ProfileCard;
  agentCard: ProfileCard;
  menus: ProfileMenu[];
}

export interface ProfileCard {
  title: string;
  subtitle: string;
  buttonText: string;
  targetUrl: string;
}

export interface ProfileMenu {
  code: string;
  name: string;
  icon: string;
  actionType: 'ROUTE' | 'LINK' | 'CUSTOMER_SERVICE';
  actionValue: string;
}
```

### 7.8 移动端 Tabbar

截图中的底部导航固定四项：

```text
首页: /home
模板: /templates
历史: /history
我的: /profile
```

实现建议：

- 使用 Vant `Tabbar`
- 每个路由页面底部预留 `padding-bottom: 64px`
- 高亮色使用蓝色，例如 `#3478f6`
- 图标可以用 IconFont、本地 PNG 或 Vant Icon
- Tabbar 固定在底部，背景使用 `#101010`

### 7.9 Axios 封装

```ts
import axios from 'axios';

export const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  timeout: 60000
});

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

http.interceptors.response.use(
  (response) => response.data,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem('token');
      location.href = '/login';
    }
    return Promise.reject(error);
  }
);
```

`src/api/auth.ts` 建议：

```ts
import { http } from './http';

export function getCaptcha() {
  return http.get('/auth/captcha');
}

export function login(data: {
  username: string;
  password: string;
  captchaId: string;
  captchaCode: string;
}) {
  return http.post('/auth/login', data);
}

export function register(data: {
  username: string;
  password: string;
  confirmPassword: string;
  captchaId: string;
  captchaCode: string;
}) {
  return http.post('/auth/register', data);
}

export function logout() {
  return http.post('/auth/logout');
}
```

## 8. 安全与限制

必须注意：

- AI API Key 只能放后端，不能出现在前端代码里
- 密码必须使用 BCrypt、Argon2 等单向哈希保存，不能明文保存
- 图形验证码必须保存在 Redis 并设置短过期时间
- 登录和注册接口都要做 IP 限流，防止暴力破解和批量注册
- 首页、模板页、模板详情允许游客访问
- 所有生成接口、历史记录接口必须要求登录
- 对普通用户做每日次数限制
- 对接口做 IP 限流和用户限流
- 对输入内容做长度限制
- 对生成内容做敏感词或内容安全审核
- 保存 AI 调用日志，方便排查费用异常
- 后台接口必须区分管理员权限

推荐限制：

```text
免费用户：每日 3 次
注册用户：赠送 10 次
会员用户：按套餐限制
单次输入：最多 5000 字
单次输出：最多 3000 字
同一用户：每 10 秒最多请求 1 次生成
同一 IP：每分钟最多 20 次请求
```

## 9. 部署方案

### 9.1 开发环境

```text
前端：http://localhost:5173
后端：http://localhost:8080
MySQL：localhost:3306
Redis：localhost:6379
```

前端 `.env.development`：

```env
VITE_API_BASE_URL=http://localhost:8080/api
```

后端 `application-dev.yml`：

```yaml
server:
  port: 8080

spring:
  datasource:
    url: jdbc:mysql://localhost:3306/yunxi_ai?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
    username: root
    password: your_password
  data:
    redis:
      host: localhost
      port: 6379

ai:
  provider: openai
  api-key: ${AI_API_KEY}
  base-url: ${AI_BASE_URL}
  model: ${AI_MODEL}
```

### 9.2 生产环境

推荐部署：

```text
Nginx
  |
  +-- /            -> Vue dist 静态资源
  +-- /api/        -> Spring Boot 8080

Spring Boot
  |
MySQL + Redis
```

Nginx 示例：

```nginx
server {
    listen 443 ssl;
    server_name your-domain.com;

    root /www/yunxi-ai/frontend/dist;
    index index.html;

    location / {
        try_files $uri $uri/ /index.html;
    }

    location /api/ {
        proxy_pass http://127.0.0.1:8080/api/;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    }
}
```

## 10. 开发里程碑

### 第一阶段：MVP

目标：先做出可以生成文案的版本。

- 初始化 Vue3 项目
- 初始化 Spring Boot 项目
- 完成用户名注册、用户名登录、图形验证码接口
- 完成用户表
- 完成 AI 工具表
- 完成生成记录表
- 完成首页
- 完成登录页和注册页
- 完成生成页
- 完成普通生成接口
- 完成历史记录页

### 第二阶段：产品化

- 完善忘记密码、修改密码、账号设置
- 按需接入手机号绑定或微信登录
- 加入会员次数限制
- 加入流式输出
- 加入模板页
- 加入复制、重新生成
- 加入内容安全审核
- 加入后台管理

### 第三阶段：商业化

- 微信支付 / 支付宝支付
- 会员套餐
- 邀请返利
- 分销渠道统计
- AI 成本统计
- 多模型切换
- 管理后台数据看板

## 11. 推荐开发顺序

```text
1. 建库建表
2. Spring Boot 启动成功
3. 实现统一返回和异常处理
4. 实现图形验证码、用户名注册、用户名登录
5. 实现登录鉴权和 token 校验
6. 实现 AI 工具列表接口
7. 实现 AI 生成接口
8. 实现生成记录接口
9. Vue 项目搭建
10. 登录页和注册页静态 UI
11. 接入图形验证码、注册、登录接口
12. 首页静态 UI
13. 接入工具列表接口
14. 生成页静态 UI
15. 接入生成接口
16. 模板页静态 UI 和分组接口接入
17. 历史页接入
18. 我的页接入用户中心接口
19. 移动端适配
20. 部署上线
```

### 11.1 开发步骤明细

| 步骤 | 目标 | 产出文件/模块 | 验证方式 | 状态 |
| --- | --- | --- | --- | --- |
| 1 | 建库建表 | `database/schema.sql`、`database/seed.sql`、`database/README.md` | MySQL 中存在 7 张业务表，种子数据可查询 | 已完成 |
| 2 | Spring Boot 启动成功 | `backend/` 后端工程、启动类、健康检查接口 | 访问 `GET /api/health` 返回 `ok` | 已完成 |
| 3 | 统一返回和异常处理 | `ApiResult`、全局异常处理、基础错误码 | 接口成功/失败格式统一 | 已完成 |
| 4 | 图形验证码、注册、登录 | `auth` 模块、验证码存储抽象、BCrypt 密码 | 注册成功、登录返回 token | 已完成 |
| 5 | 登录鉴权和 token 校验 | 拦截器、用户上下文、用户信息接口 | 受保护接口未登录返回 `code=401` | 已完成 |
| 6 | AI 工具列表接口 | `ai_tool_category`、`ai_tool` 查询接口 | 首页和模板页能拿到工具数据 | 已完成 |
| 7 | AI 生成接口 | Prompt 拼接、AI Provider 抽象、生成记录落库、扣次数 | 登录用户能提交生成请求 | 已完成 |
| 8 | 生成记录接口 | 生成记录列表、详情、删除、用户隔离 | 历史页能查询用户记录 | 已完成 |
| 9 | Vue 项目搭建 | `frontend/` 前端工程、路由、状态管理 | 首页能在浏览器打开 | 已完成 |
| 10 | 登录页和注册页 UI | `LoginView`、`RegisterView` | 页面与截图结构一致，且使用用户名登录/注册 | 已完成 |
| 11 | 接入认证接口 | `auth.ts`、token 保存、redirect 回跳 | 点击工具登录后回到生成页 | 已完成 |
| 12 | 首页静态 UI | `HomeView`、工具卡片、Tabbar | 游客直接进入首页 | 已完成 |
| 13 | 首页接口接入 | 首页调用 `/api/ai/tools` | 首页工具由后端返回 | 已完成 |
| 14 | 生成页静态 UI | 动态表单、生成按钮、结果区 | 能渲染不同工具表单 | 已完成 |
| 15 | 接入生成接口 | `/api/ai/generate` | 登录用户能得到 AI 输出 | 已完成 |
| 16 | 模板页接入 | 模板分组、搜索、两列卡片 | 模板页按分类展示 | 已完成 |
| 17 | 历史页接入 | 历史列表、详情、删除 | 能查看和删除生成记录 | 已完成 |
| 18 | 我的页接入 | 未登录态、会员卡、代理卡、菜单 | 游客可看未登录态，登录后显示用户信息 | 已完成 |
| 19 | 移动端适配 | 375px 到 430px 主流移动端 | 主要页面无遮挡和横向滚动 | 已完成 |
| 20 | 部署上线 | Nginx、后端进程、数据库、Redis | 域名 HTTPS 可访问 | 待开发 |
| 21 | 管理员后台 MVP | `frontend-admin/`、`/api/admin/**` | 管理员可登录并查看统计、用户、工具、生成记录 | 已完成 |

第一步已经对应到项目文件：

```text
database/schema.sql: 建库建表
database/seed.sql: 初始化工具分类、AI 工具、会员套餐、个人中心菜单
database/README.md: 数据库脚本执行说明
```

第二步已经对应到项目文件：

```text
backend/pom.xml: Spring Boot 2.7.18 后端依赖配置，兼容当前 Java 8 环境
backend/src/main/java/com/yunxi/ai/YunxiAiApplication.java: 后端启动类
backend/src/main/java/com/yunxi/ai/common/api/ApiResult.java: 统一返回结构雏形
backend/src/main/java/com/yunxi/ai/module/health/HealthController.java: 健康检查接口
backend/src/main/resources/application.yml: 应用基础配置
backend/README.md: 后端启动和验证说明
```

第三步已经对应到项目文件：

```text
backend/src/main/java/com/yunxi/ai/common/api/ApiResult.java: 统一返回结构
backend/src/main/java/com/yunxi/ai/common/api/ErrorCode.java: 全局错误码
backend/src/main/java/com/yunxi/ai/common/exception/BusinessException.java: 业务异常
backend/src/main/java/com/yunxi/ai/common/exception/GlobalExceptionHandler.java: 全局异常处理
backend/src/main/java/com/yunxi/ai/module/health/DevExceptionController.java: dev 环境异常格式验证接口
backend/src/test/java/com/yunxi/ai/ApiExceptionHandlingTest.java: 统一返回和异常处理测试
```

第四步已经对应到项目文件：

```text
backend/src/main/java/com/yunxi/ai/module/auth/AuthController.java: 认证接口
backend/src/main/java/com/yunxi/ai/module/auth/AuthService.java: 注册、登录、退出登录业务
backend/src/main/java/com/yunxi/ai/module/auth/CaptchaService.java: 图形验证码生成
backend/src/main/java/com/yunxi/ai/module/auth/dto/: 认证请求和响应 DTO
backend/src/main/java/com/yunxi/ai/module/auth/store/CaptchaStore.java: 验证码存储抽象
backend/src/main/java/com/yunxi/ai/module/auth/store/InMemoryCaptchaStore.java: 开发环境内存验证码存储
backend/src/main/java/com/yunxi/ai/module/auth/store/AuthTokenStore.java: token 存储抽象
backend/src/main/java/com/yunxi/ai/module/auth/store/InMemoryAuthTokenStore.java: 开发环境内存 token 存储
backend/src/main/java/com/yunxi/ai/module/user/UserRepository.java: 用户表数据库访问
backend/src/test/java/com/yunxi/ai/AuthControllerTest.java: 验证码、注册、登录接口测试
```

第五步已经对应到项目文件：

```text
backend/src/main/java/com/yunxi/ai/common/security/AuthInterceptor.java: token 鉴权拦截器
backend/src/main/java/com/yunxi/ai/common/security/CurrentUser.java: 当前登录用户上下文
backend/src/main/java/com/yunxi/ai/common/security/UserSession.java: 当前请求登录会话
backend/src/main/java/com/yunxi/ai/common/security/AuthTokenResolver.java: Authorization token 解析
backend/src/main/java/com/yunxi/ai/common/config/WebMvcConfig.java: 受保护接口路径配置
backend/src/main/java/com/yunxi/ai/module/user/UserController.java: 用户信息接口
backend/src/main/java/com/yunxi/ai/module/user/UserService.java: 用户信息业务
backend/src/main/java/com/yunxi/ai/module/user/UserRepository.java: 增加按用户 id 查询
backend/src/test/java/com/yunxi/ai/AuthControllerTest.java: 增加 profile 鉴权测试
```

第六步已经对应到项目文件：

```text
backend/src/main/java/com/yunxi/ai/module/ai/AiToolController.java: 首页工具、工具详情、模板分组、模板详情接口
backend/src/main/java/com/yunxi/ai/module/ai/AiToolService.java: 工具查询和模板分组业务
backend/src/main/java/com/yunxi/ai/module/ai/AiToolRepository.java: AI 工具和分类数据库查询
backend/src/main/java/com/yunxi/ai/module/ai/AiTool.java: AI 工具实体
backend/src/main/java/com/yunxi/ai/module/ai/AiToolCategory.java: AI 工具分类实体
backend/src/main/java/com/yunxi/ai/module/ai/dto/: 工具列表和模板分组响应 DTO
backend/src/test/java/com/yunxi/ai/AiToolControllerTest.java: 工具接口测试
```

第七步已经对应到项目文件：

```text
backend/src/main/java/com/yunxi/ai/module/generation/AiGenerateController.java: AI 生成接口
backend/src/main/java/com/yunxi/ai/module/generation/AiGenerateService.java: 生成业务流程
backend/src/main/java/com/yunxi/ai/module/generation/PromptRenderer.java: Prompt 模板变量替换
backend/src/main/java/com/yunxi/ai/module/generation/GenerationRecordRepository.java: 生成记录落库和状态更新
backend/src/main/java/com/yunxi/ai/module/generation/provider/AiProvider.java: AI Provider 抽象
backend/src/main/java/com/yunxi/ai/module/generation/provider/MockAiProvider.java: 开发环境 Mock 生成实现
backend/src/main/java/com/yunxi/ai/module/generation/dto/: 生成请求和响应 DTO
backend/src/main/java/com/yunxi/ai/module/user/UserRepository.java: 增加生成次数扣减
backend/src/test/java/com/yunxi/ai/AiGenerateControllerTest.java: 生成接口测试
```

当前开发环境没有配置真实大模型 API Key，`MockAiProvider` 用于先跑通业务闭环。后续接入真实模型时新增 Provider 实现，并替换 Spring Bean 即可。

第八步已经对应到项目文件：

```text
backend/src/main/java/com/yunxi/ai/module/generation/HistoryController.java: 历史记录接口
backend/src/main/java/com/yunxi/ai/module/generation/HistoryService.java: 历史记录分页、详情、删除业务
backend/src/main/java/com/yunxi/ai/module/generation/GenerationRecordRepository.java: 增加历史查询和删除
backend/src/main/java/com/yunxi/ai/module/generation/dto/PageResponse.java: 分页响应
backend/src/main/java/com/yunxi/ai/module/generation/dto/GenerationRecordSummaryResponse.java: 历史列表项
backend/src/main/java/com/yunxi/ai/module/generation/dto/GenerationRecordDetailResponse.java: 历史详情
backend/src/test/java/com/yunxi/ai/HistoryControllerTest.java: 历史记录接口和用户隔离测试
```

第九步已经对应到项目文件：

```text
frontend/package.json: 前端依赖和脚本
frontend/vite.config.ts: Vite 配置和 /api 代理
frontend/src/main.ts: Vue 应用入口
frontend/src/router/index.ts: 前端路由和登录守卫
frontend/src/stores/auth.ts: token 状态管理
frontend/src/api/: 后端接口封装
frontend/src/layouts/MobileLayout.vue: 移动端基础布局
frontend/src/components/AppTabbar.vue: 底部导航
frontend/src/views/: 首页、模板页、我的、登录、注册、生成、历史等页面骨架
frontend/README.md: 前端启动和构建说明
```

当前前端先不引入 Vant，使用原生 Vue + CSS 完成骨架，避免依赖安装阻塞。后续第 10 步细化登录/注册 UI 时，可继续保持原生实现，或再评估是否引入组件库。

第十步已经对应到项目文件：

```text
frontend/src/views/LoginView.vue: 用户名登录页 UI，包含 Logo、用户名、图形验证码、密码、协议勾选、注册入口
frontend/src/views/RegisterView.vue: 用户名注册页 UI，包含顶部返回栏、用户名、图形验证码、密码、确认密码、协议勾选、登录入口
frontend/src/styles.css: 登录/注册共用暗色表单、圆角输入框、验证码块、蓝色主按钮、协议区样式
```

登录和注册页面已经按“用户名模式”实现，当前不展示手机号输入和短信验证码；真实提交逻辑放到第 11 步接入 `/api/auth/login` 与 `/api/auth/register`。

第十一步已经对应到项目文件：

```text
frontend/src/api/http.ts: 统一解包后端 ApiResult，业务错误进入 catch，401 时清理 token 并跳转登录页
frontend/src/api/auth.ts: 图形验证码、用户名登录、用户名注册、退出登录接口封装
frontend/src/stores/auth.ts: 保存 token 和用户信息到 localStorage，提供登录状态和显示名
frontend/src/views/LoginView.vue: 加载真实图形验证码，提交 `/api/auth/login`，成功后按 redirect 回跳
frontend/src/views/RegisterView.vue: 加载真实图形验证码，提交 `/api/auth/register`，成功后进入首页
frontend/src/router/index.ts: 受保护页面未登录时跳转 `/login?redirect=目标地址`
```

第 11 步验证命令：

```bash
cd frontend
npm.cmd run typecheck
npm.cmd run build

cd ../backend
%TEMP%\apache-maven-3.8.8\bin\mvn.cmd -q test
```

第十二步已经对应到项目文件：

```text
frontend/src/views/HomeView.vue: 首页 Banner、教程入口、核心工具卡片、文案工具分组、生成记录入口
frontend/src/components/AppTabbar.vue: 首页、模板、历史、我的底部导航，使用 CSS 图标和高亮状态
frontend/src/layouts/MobileLayout.vue: 继续承载移动端页面基础布局和底部导航
```

首页行为说明：

```text
游客访问 /home 时直接展示首页。
点击首页工具时，如果未登录，跳转 /login?redirect=/generate/{toolCode}。
登录成功后会回到原工具生成页。
首页工具卡片优先使用 /api/ai/tools 返回的数据，接口不可用时使用本地默认卡片兜底。
```

第 12 步验证命令：

```bash
cd frontend
npm.cmd run typecheck
npm.cmd run build
```

第十三步已经对应到项目文件：

```text
frontend/src/api/ai.ts: `getHomeTools()` 封装 `GET /api/ai/tools`
frontend/src/views/HomeView.vue: 页面挂载时调用 `getHomeTools()`，按工具 code 映射首页核心卡片
frontend/vite.config.ts: 开发环境 `/api` 代理到 `http://localhost:8080`
backend/src/main/java/com/yunxi/ai/module/ai/AiToolController.java: `GET /api/ai/tools` 后端接口
```

第 13 步验证方式：

```bash
curl.exe -s http://localhost:5173/api/ai/tools
```

返回 `code=0` 且包含 `ARTICLE_REWRITE`、`LINK_REWRITE`、`COPY_REWRITE`、`MULTI_ARTICLE_FUSION` 即通过。

第十四步已经对应到项目文件：

```text
frontend/src/api/ai.ts: 增加 `AiToolInputField` 类型，明确 input、textarea、select、number 字段
frontend/src/views/GenerateView.vue: 根据工具详情的 `inputSchema` 动态渲染表单、生成按钮、结果区、必填校验和返回按钮
frontend/src/router/index.ts: `/generate/:toolCode` 继续保持登录保护，游客点击工具先进入登录页
```

生成页当前行为：

```text
进入 /generate/{toolCode} 后，页面调用 /api/ai/tools/{toolCode} 获取工具名称、描述和表单字段。
textarea、select、number、input 会按后端配置自动渲染。
点击生成时先做前端必填校验，并在结果区显示本地预览内容。
真实 AI 生成接口在第 15 步接入 /api/ai/generate。
```

第 14 步验证命令：

```bash
cd frontend
npm.cmd run typecheck
npm.cmd run build
```

第十五步已经对应到项目文件：

```text
frontend/src/api/ai.ts: `generate()` 封装 `POST /api/ai/generate`
frontend/src/views/GenerateView.vue: 生成按钮提交工具 code 和表单 input，展示后端返回内容，生成成功后可进入历史详情
backend/src/main/java/com/yunxi/ai/module/generation/AiGenerateController.java: 生成接口
backend/src/main/java/com/yunxi/ai/module/generation/AiGenerateService.java: Prompt 拼接、Mock AI 调用、生成记录落库、扣减次数
```

生成接口说明：

```text
POST /api/ai/generate 需要登录 token。
请求体包含 toolCode 和 input。
后端当前使用 MockAiProvider，返回内容会写入 generation_record。
前端生成成功后显示 output content，并保留 recordId 用于跳转历史详情。
```

第 15 步验证命令：

```bash
cd frontend
npm.cmd run typecheck
npm.cmd run build

cd ../backend
%TEMP%\apache-maven-3.8.8\bin\mvn.cmd -q test
```

第十六步已经对应到项目文件：

```text
frontend/src/api/template.ts: `getTemplateGroups(keyword)` 封装 `GET /api/templates/groups`
frontend/src/views/TemplateView.vue: 模板搜索、加载态、空状态、分类分组、两列模板卡片、未登录跳转登录
backend/src/main/java/com/yunxi/ai/module/ai/AiToolController.java: `GET /api/templates/groups` 和 `GET /api/templates/{toolCode}`
database/seed.sql: 新媒体运营、短视频创作、电商卖货、直播话术等模板种子数据
```

模板页行为说明：

```text
游客可以直接访问 /templates。
页面会按分类展示模板工具，并支持输入关键词搜索。
点击模板工具时，如果未登录，跳转 /login?redirect=/generate/{toolCode}。
登录后会进入对应生成页，并复用第 14、15 步的动态表单和生成接口。
```

第 16 步验证命令：

```bash
cd frontend
npm.cmd run typecheck
npm.cmd run build

curl.exe -s http://localhost:5173/api/templates/groups
```

第十七步已经对应到项目文件：

```text
frontend/src/api/history.ts: 历史列表、详情、删除接口封装
frontend/src/views/HistoryView.vue: 历史记录列表、刷新、空状态、分页加载更多、状态展示
frontend/src/views/HistoryDetailView.vue: 历史详情、输入内容格式化、生成结果、元信息、删除记录
backend/src/main/java/com/yunxi/ai/module/generation/HistoryController.java: `GET /api/history`、`GET /api/history/{id}`、`DELETE /api/history/{id}`
backend/src/main/java/com/yunxi/ai/module/generation/HistoryService.java: 历史记录查询、详情和删除业务
```

历史页行为说明：

```text
/history 和 /history/{id} 都需要登录。
历史列表按分页返回，支持加载更多。
点击列表项进入详情页。
详情页展示输入 JSON、生成结果、模型、token、时间和状态。
删除记录后返回历史列表。
```

第 17 步验证命令：

```bash
cd frontend
npm.cmd run typecheck
npm.cmd run build

cd ../backend
%TEMP%\apache-maven-3.8.8\bin\mvn.cmd -q test
```

第十八步已经对应到项目文件：

```text
backend/src/main/java/com/yunxi/ai/module/user/UserController.java: 增加 `GET /api/user/center`
backend/src/main/java/com/yunxi/ai/module/user/UserService.java: 个人中心聚合用户信息和菜单
backend/src/main/java/com/yunxi/ai/module/user/UserRepository.java: 查询 `profile_menu` 菜单配置
backend/src/main/java/com/yunxi/ai/module/user/dto/ProfileMenuResponse.java: 个人中心菜单响应
backend/src/main/java/com/yunxi/ai/module/user/dto/UserCenterResponse.java: 个人中心聚合响应
frontend/src/api/user.ts: `getUserCenter()` 接口封装
frontend/src/stores/auth.ts: 增加 `setUser()`，用于刷新本地用户信息
frontend/src/views/ProfileView.vue: 未登录/已登录头部、会员卡、代理卡、菜单、退出登录
```

我的页行为说明：

```text
游客可以直接访问 /profile，展示未登录态、会员卡、代理卡和菜单。
如果请求携带有效 token，/api/user/center 会返回 user 和 menus。
前端登录后显示昵称、剩余生成次数；未登录点击头像区域跳转登录页。
菜单来自 profile_menu 表，当前包含联系客服、个人设置、意见反馈。
```

第 18 步验证命令：

```bash
cd frontend
npm.cmd run typecheck
npm.cmd run build

cd ../backend
%TEMP%\apache-maven-3.8.8\bin\mvn.cmd -q test
```

第十九步已经对应到项目文件：

```text
frontend/src/styles.css: 全局页面宽度、横向溢出控制、移动端安全区和无底部栏页面 padding
frontend/src/layouts/MobileLayout.vue: 支持无底部导航页面自动减少底部留白
frontend/src/components/AppTabbar.vue: 固定底部导航高度、图标和文字尺寸，避免首页滚动时标签被挤出
frontend/src/views/HomeView.vue: 首页 Banner、教程入口、核心工具卡片、文案工具卡片自适应
frontend/src/views/TemplateView.vue: 模板搜索框、分类标题、两列模板卡片自适应
frontend/src/views/GenerateView.vue: 生成页头部、动态表单、结果操作区自适应
frontend/src/views/HistoryView.vue: 历史列表项、状态标签和工具图标自适应
frontend/src/views/ProfileView.vue: 个人中心头像、会员/代理入口、快捷菜单自适应
frontend/src/views/MemberView.vue: 会员/代理支付套餐、支付方式、固定支付栏自适应
frontend/src/views/AgentView.vue: 代理套餐卡片、价格、权益和开通须知自适应
frontend/src/views/SettingsView.vue: 设置页资料卡、弹窗、邮箱/图形验证码输入区自适应
frontend/src/views/TutorialView.vue: 教程分类栏和文章卡片自适应
frontend/src/views/ArticleLibraryView.vue: 文章频道两列卡片自适应
```

移动端适配说明：

```text
适配目标宽度为 375px 到 430px。
主要页面使用 clamp、minmax 和安全区 padding 保持字号、卡片、图标在主流手机宽度下自然缩放。
列表、卡片、底部栏和固定支付栏均限制横向溢出，避免页面出现横向滚动。
```

第 19 步验证命令：

```bash
cd frontend
npm.cmd run typecheck
npm.cmd run build
```

第二十一步已经对应到项目文件：

```text
backend/src/main/java/com/yunxi/ai/module/admin/: 管理员登录、token、鉴权拦截器、统计和列表接口
backend/src/test/java/com/yunxi/ai/AdminControllerTest.java: 管理员登录和接口鉴权测试
frontend-admin/: 独立管理后台前端工程
frontend-admin/src/views/LoginView.vue: 管理员登录页
frontend-admin/src/views/DashboardView.vue: 仪表盘统计
frontend-admin/src/views/UsersView.vue: 用户列表
frontend-admin/src/views/ToolsView.vue: AI 工具列表
frontend-admin/src/views/GenerationsView.vue: 生成记录列表
frontend-admin/src/layouts/AdminLayout.vue: 后台左侧菜单和顶部栏
frontend-admin/README.md: 管理后台启动说明
```

管理员后台说明：

```text
默认账号：admin
默认密码：Admin@123
后端接口前缀：/api/admin
管理端地址：http://localhost:5174/login
```

第 21 步验证命令：

```bash
cd backend
%TEMP%\apache-maven-3.8.8\bin\mvn.cmd -q test

cd ../frontend-admin
npm.cmd run typecheck
npm.cmd run build
```

## 12. 最小可用版本接口清单

MVP 只需要这些接口：

```text
GET    /api/auth/captcha
POST   /api/auth/register
POST   /api/auth/login
POST   /api/auth/logout
GET    /api/user/profile
GET    /api/ai/tools              游客可访问
GET    /api/ai/tools/{toolCode}   游客可访问
GET    /api/templates/groups      游客可访问
GET    /api/templates/{toolCode}  游客可访问
POST   /api/ai/generate           需要登录
GET    /api/history               需要登录
GET    /api/history/{id}          需要登录
DELETE /api/history/{id}          需要登录
GET    /api/user/center           游客可访问，登录后返回用户信息
```

## 13. 开发注意事项

- Prompt 模板放数据库，方便后台调整，不要写死在代码里
- 用户进入网站默认打开首页，不要在全局路由守卫里把游客直接拦到登录页
- 首页和模板页点击工具时再判断登录状态，未登录跳 `/login?redirect=/generate/{toolCode}`
- 登录成功后必须回跳 `redirect`，让用户继续刚才想使用的工具
- 生成记录必须落库，否则用户刷新页面后结果会丢
- 长文本生成建议用 SSE
- 前端不要直接保存用户会员状态，应该每次进入“我的”页面重新请求后端
- MVP 阶段不要开发短信验证码登录，先把用户名注册、用户名登录跑通
- 注册和登录的图形验证码只用于防刷，不作为身份凭证
- 密码重置如果暂时没有邮箱或手机号绑定，可以先做“联系客服重置”流程
- 所有扣次数逻辑必须放后端
- AI 调用失败时不要扣次数
- 请求 AI 前先创建 PENDING 记录，失败时更新为 FAILED
- 对生成接口加幂等或防重复点击逻辑
- 后端日志不要打印完整 API Key
- 管理后台可以晚一点做，先把前台闭环跑通

## 14. 参考页面结构

```text
首页
  - Banner: 云羲AI，为自媒体而生
  - 教程入口
  - 核心入口：文章库、链接改写、文案改写
  - 文案工具：多文融合、文案改写、标题生成、摘要生成
  - 最近生成记录

登录
  - Logo
  - 用户名输入框
  - 图形验证码输入框
  - 密码输入框
  - 忘记密码
  - 注册账号
  - 协议勾选
  - 登录按钮

注册
  - 返回按钮
  - 用户名输入框
  - 图形验证码输入框
  - 密码输入框
  - 确认密码输入框
  - 协议勾选
  - 注册按钮
  - 已有账号？去登陆

模板
  - 顶部搜索框：请输入关键词搜索
  - 新媒体运营
    - 小红书创作
    - 广告创意
    - 今日头条创作
    - 公众号文案
    - 知乎问答
    - 团购话术
    - 朋友圈文案
    - 无人直播话术
    - 微博创作
    - 快手文案创作
    - 抖音文案创作
    - 闲鱼卖货文案
  - 短视频创作
    - 短视频脚本
    - 直播间话术

历史
  - 记录列表
  - 记录详情

我的
  - 顶部用户信息：头像、昵称、未登录状态
  - 充值会员卡片：去开通
  - 加入代理卡片：查看
  - 快捷入口：联系客服、个人设置、意见反馈
  - 底部 Tabbar：我的高亮
```

## 15. 一句话架构原则

前端只负责展示和交互，后端负责登录、权限、扣次数、拼 Prompt、调用 AI、保存记录和支付；AI Key 永远只放后端。

