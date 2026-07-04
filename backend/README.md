# Yunxi AI Backend

Spring Boot 后端工程。

当前本机环境：

- Java 8
- Spring Boot 2.7.18
- MySQL 服务端 5.5.62
- Redis 暂未安装，开发环境验证码和 token 暂用内存存储

启动方式：

```bash
mvn spring-boot:run
```

如果本机没有安装 Maven，可以先安装 Maven，或者使用临时 Maven 目录执行。

也可以先打包再启动：

```bash
mvn -DskipTests package
java -jar target/yunxi-ai-backend-0.0.1-SNAPSHOT.jar
```

健康检查：

```http
GET http://localhost:8080/api/health
```

成功返回：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "status": "ok",
    "service": "yunxi-ai-backend"
  }
}
```

认证接口：

```http
GET http://localhost:8080/api/auth/captcha
```

```http
POST http://localhost:8080/api/auth/register
Content-Type: application/json

{
  "username": "zhangsan",
  "captchaId": "captcha-id",
  "captchaCode": "ABCD",
  "password": "abc123456",
  "confirmPassword": "abc123456"
}
```

```http
POST http://localhost:8080/api/auth/login
Content-Type: application/json

{
  "username": "zhangsan",
  "password": "abc123456",
  "captchaId": "captcha-id",
  "captchaCode": "ABCD"
}
```

受保护接口示例：

```http
GET http://localhost:8080/api/user/profile
Authorization: Bearer <token>
```

未带 token 或 token 无效时，统一返回：

```json
{
  "code": 401,
  "message": "请先登录",
  "data": null,
  "timestamp": 1779800000000
}
```

AI 工具公开接口：

```http
GET http://localhost:8080/api/ai/tools
```

返回首页核心工具，如文章改写、链接改写、文案改写、多文融合。

```http
GET http://localhost:8080/api/ai/tools/ARTICLE_REWRITE
```

返回指定工具详情和 `inputSchema`，用于前端动态渲染生成表单。

```http
GET http://localhost:8080/api/templates/groups
```

返回模板页分组工具，游客可访问。

```http
GET http://localhost:8080/api/templates/groups?keyword=小红书
```

按关键词搜索模板工具，并保留分类分组。

```http
GET http://localhost:8080/api/templates/XIAOHONGSHU_CREATE
```

返回模板详情。

AI 生成接口：

```http
POST http://localhost:8080/api/ai/generate
Authorization: Bearer <token>
Content-Type: application/json

{
  "toolCode": "ARTICLE_REWRITE",
  "input": {
    "content": "这是一段需要改写的测试文章。",
    "style": "公众号",
    "wordCount": 800
  }
}
```

当前开发环境使用 `MockAiProvider`，会返回模拟生成结果，并完整执行：

- 校验登录 token
- 查询 AI 工具和 Prompt 模板
- 替换 Prompt 变量
- 创建 `PENDING` 生成记录
- 生成成功后更新为 `SUCCESS`
- 扣减用户剩余生成次数

真实模型接入：

后端已支持 DeepSeek OpenAI 兼容接口。API Key 不写入代码，启动前通过环境变量设置：

```powershell
$env:DEEPSEEK_API_KEY="你的新 DeepSeek API Key"
$env:YUNXI_AI_DEFAULT_MODEL_CODE="DEEPSEEK_CHAT"
mvn spring-boot:run
```

也可以保留默认 `MOCK_DEFAULT`，然后在管理后台的“模型管理 / 工具管理”中把某个 AI 工具绑定到 `DEEPSEEK_CHAT` 或 `DEEPSEEK_REASONER`。

历史记录接口：

```http
GET http://localhost:8080/api/history?page=1&pageSize=20
Authorization: Bearer <token>
```

返回当前登录用户的生成记录分页列表。

```http
GET http://localhost:8080/api/history/{id}
Authorization: Bearer <token>
```

返回当前登录用户自己的生成记录详情。

```http
DELETE http://localhost:8080/api/history/{id}
Authorization: Bearer <token>
```

删除当前登录用户自己的生成记录。访问其他用户的记录会返回 `code=404`。

管理员后台接口：

```http
POST http://localhost:8080/api/admin/auth/login
Content-Type: application/json

{
  "username": "admin",
  "password": "Admin@123"
}
```

管理员接口需要携带返回的后台 token：

```http
GET http://localhost:8080/api/admin/dashboard/stats
Authorization: Bearer <admin-token>
```

当前已提供：

- `GET /api/admin/dashboard/stats`
- `GET /api/admin/users`
- `POST /api/admin/users`
- `PUT /api/admin/users/{id}`
- `PATCH /api/admin/users/{id}/status`
- `DELETE /api/admin/users/{id}`
- `GET /api/admin/models`
- `POST /api/admin/models`
- `PUT /api/admin/models/{id}`
- `PATCH /api/admin/models/{id}/enabled`
- `DELETE /api/admin/models/{id}`
- `GET /api/admin/tools`
- `POST /api/admin/tools`
- `PUT /api/admin/tools/{id}`
- `PATCH /api/admin/tools/{id}/enabled`
- `DELETE /api/admin/tools/{id}`
- `GET /api/admin/generations`

测试覆盖：

```bash
mvn test
```

已覆盖：

- 健康检查统一返回
- 业务异常统一返回
- 参数校验异常统一返回
- 图形验证码接口
- 用户名注册
- 用户名登录
- 错误验证码拦截
- 受保护接口缺少 token 时返回 `code=401`
- 携带有效 token 可以访问 `/api/user/profile`
- 首页工具公开访问
- 工具详情返回 `inputSchema`
- 模板分组公开访问
- 模板关键词搜索
- 不存在工具返回 `code=20001`
- 未登录生成返回 `code=401`
- 登录后生成成功并创建记录
- 生成成功后扣减用户剩余次数
- 不存在工具生成返回 `code=20001`
- 历史列表未登录返回 `code=401`
- 历史列表、详情、删除接口可访问自己的记录
- 不能查看其他用户的生成记录
- 管理员登录
- 管理员接口缺少 token 返回 `code=401`
- 管理员可访问统计和用户列表

开发环境异常格式验证：

```http
GET http://localhost:8080/api/dev/business-error
```

返回：

```json
{
  "code": 20001,
  "message": "AI 工具不存在",
  "data": null,
  "timestamp": 1779801812061
}
```

```http
POST http://localhost:8080/api/dev/validation-error
Content-Type: application/json

{}
```

返回：

```json
{
  "code": 400,
  "message": "name 不能为空",
  "data": null,
  "timestamp": 1779801812062
}
```
