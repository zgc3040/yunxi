# TheOnly (niuma.tech) 安全审计报告

**日期**: 2026-06-20
**范围**: 生产域名黑盒 + 源码审计 + 依赖扫描
**审计方法**: 非破坏性黑盒检查 + 白盒源码审计 + npm/maven 依赖扫描

---

## 执行摘要

本次审计共发现 **2 个高风险、5 个中风险、5 个低风险** 问题。核心业务逻辑（SQL 注入、IDOR、支付安全、CSRF）**未发现漏洞**，整体安全架构设计良好。主要风险集中在 **Mock 短信验证码后门** 和 **nginx 安全头缺失** 两个方面，需要立即修复。

| 等级 | 数量 | 说明 |
|------|------|------|
| 🔴 Critical | 1 | Mock SMS 万能验证码 |
| 🟠 High | 1 | 生产环境 nginx 缺少安全头 |
| 🟡 Medium | 5 | Cookie Secure、Auth 拦截器、Redis 无密码等 |
| 🟢 Low | 4 | 限流、错误信息、Token 熵值等 |
| ✅ Pass | 10 | SQL 注入、IDOR、支付、CSRF、XSS 等 |

---

## 🔴 Critical — 必须立即修复

### C-1: Mock SMS 万能验证码后门

- **文件**: `AuthService.java` 第 357-360 行
- **描述**: 当 `smsSender.isMockProvider()` 返回 `true` 时，`createCode()` 固定返回 `"123456"`。如果生产环境误启用 mock provider，攻击者可以用 `123456` 登录任意手机号。
- **影响**: 任意账户接管
- **修复**: 删除 mock 特殊分支，所有环境统一生成随机验证码：
  ```java
  return String.format("%06d", RANDOM.nextInt(1_000_000));
  ```
  或在启动时断言 mock provider 不可在非 dev 环境激活。

---

## 🟠 High — 尽快修复

### H-1: 生产 nginx 缺少安全响应头

- **文件**: 服务器 `/etc/nginx/sites-available/yunxi`
- **描述**: 静态 HTML 页面（由 nginx 直接返回）缺少 CSP、X-Frame-Options、X-Content-Type-Options、Referrer-Policy、Permissions-Policy、HSTS 等安全头。
- **影响**: 
  - 缺少 X-Frame-Options → 可被 iframe 嵌入（点击劫持）
  - 缺少 CSP → XSS 攻击面增大
  - 缺少 HSTS → 可被 SSL 剥离攻击
- **修复**: 在 nginx 配置中 include security-headers：
  ```nginx
  include /etc/nginx/snippets/yunxi-security-headers.inc;
  ```
  或直接在 deploy.sh 中生成的配置里添加安全头。

---

## 🟡 Medium — 建议修复

### M-1: Cookie Secure 标志依赖请求协议

- **文件**: `AuthCookieService.java` 第 68 行
- **描述**: `secure(request.isSecure())` 仅在请求为 HTTPS 时设置 Secure 标志。如果反向代理未正确传递 `X-Forwarded-Proto`，cookie 可能被明文传输。
- **修复**: 生产环境强制 `secure(true)`。

### M-2: AuthTokenInterceptor 总是放行

- **文件**: `AuthTokenInterceptor.java` 第 37 行
- **描述**: `preHandle()` 始终返回 `true`，认证逻辑依赖各 Controller 自行调用 `UserContextHolder.get()`。新增端点如果忘记检查，将允许匿名访问。
- **修复**: 引入 `@RequireAuth` 注解，在拦截器中强制执行。

### M-3: Redis 未配置密码

- **文件**: `application-mysql.yml` 第 13-14 行
- **描述**: Redis 连接仅配置 host 和 port，无密码认证。若 Redis 暴露在网络中，攻击者可篡改限流计数器、验证码缓存等数据。
- **修复**: 添加 `password: ${REDIS_PASSWORD:}` 配置。

### M-4: Admin 前端缺少路由守卫

- **文件**: `admin-frontend/src/router/`
- **描述**: 管理后台前端缺少基于角色的路由守卫，虽然后端有 `@RequireAdmin` 拦截，但前端未做权限校验。
- **修复**: 添加路由 `beforeEach` 守卫，检查用户角色。

### M-5: v-html 渲染支付宝表单

- **文件**: `PaymentPage.vue` 第 148 行
- **描述**: `v-html="alipayFormHtml"` 直接渲染支付宝返回的 HTML 表单。虽然后端做了签名验证，但前端未做 sanitize。
- **修复**: 使用 DOMPurify 或限制只允许 `<form>` 标签。

---

## 🟢 Low — 可选修复

### L-1: 支付回调无限流保护

- **文件**: `RateLimitInterceptor.java` 第 44 行
- **描述**: `/api/public/payment/*` 路径跳过限流。虽然签名验证防止伪造，但攻击者可大量发送请求消耗 CPU。
- **修复**: 对支付回调设置宽松但非零的限流（如 100/min/IP）。

### L-2: ConstraintViolationException 暴露内部信息

- **文件**: `GlobalExceptionHandler.java` 第 58 行
- **描述**: 验证异常消息直接返回客户端，可能暴露内部字段名。
- **修复**: 返回通用错误消息 `"请求参数校验失败"`。

### L-3: Session Token 熵值偏低

- **文件**: `AuthService.java` 第 137 行
- **描述**: 使用 `UUID.randomUUID()` 提供 122 位熵，现代建议使用 256 位 token。
- **修复**: 使用 `SecureRandom` 生成 32 字节 token。

### L-4: Nginx 未隐藏版本号

- **描述**: 生产 nginx 未配置 `server_tokens off`，响应头暴露 nginx 版本。
- **修复**: 在 nginx 配置中添加 `server_tokens off;`。

---

## ✅ 安全通过项

| 检查项 | 结果 |
|--------|------|
| SQL 注入 | ✅ 全部 24 个 JdbcTemplate 文件均使用参数化查询 |
| IDOR 越权 | ✅ 所有用户端接口正确校验 userId 所有权 |
| 支付安全 | ✅ 支付宝/微信支付均验证签名、app_id、金额、幂等 |
| CSRF 防护 | ✅ 双提交 Cookie + 常量时间比较 + SameSite=Lax |
| XSS (前端) | ✅ 除支付宝表单外无 v-html 使用，模板默认转义 |
| 安全头 (API) | ✅ CSP、HSTS、X-Frame-Options、Referrer-Policy 齐全 |
| 限流防暴力 | ✅ IP 级、用户级、端点级限流，含管理后台登录锁定 |
| 敏感信息 | ✅ 无硬编码密钥，凭据全部外部化到环境变量/数据库 |
| 错误处理 | ✅ 未捕获异常返回通用消息，不泄露堆栈 |
| 依赖漏洞 | ✅ npm audit 0 漏洞，Spring Boot 3.5.15 无已知 CVE |
| 密码存储 | ✅ BCrypt 哈希 |
| Token 存储 | ✅ HttpOnly Cookie + SameSite=Lax |
| 内容审核 | ✅ 用户自定义角色经过 ContentAuditService 审核 |
| 操作审计 | ✅ 管理员敏感操作通过 SensitiveAccessAuditService 记录 |

---

## 修复优先级

| 优先级 | 编号 | 操作 |
|--------|------|------|
| P0 立即 | C-1 | 确认生产环境未启用 mock SMS provider |
| P0 立即 | H-1 | nginx 配置添加 security-headers include |
| P1 本周 | M-1, M-2, M-3 | Cookie Secure、Auth 拦截器、Redis 密码 |
| P2 本月 | M-4, M-5, L-1~L-4 | 前端守卫、sanitize、限流等 |
