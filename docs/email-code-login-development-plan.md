# 邮箱验证码登录开发文档（草案）

## 目标

为云羲AI增加邮箱验证码登录能力，支持用户通过邮箱获取验证码并登录。后续可扩展为邮箱注册、绑定邮箱、找回密码、风控限制和邮件模板管理。

## 需要准备的信息

1. SMTP 服务配置
   - SMTP host，例如 `smtp.qq.com`、`smtp.163.com`、企业邮箱 SMTP
   - SMTP port，例如 `465` 或 `587`
   - 发件邮箱账号
   - SMTP 授权码或密码
   - SSL/TLS 启用方式

2. 发件人配置
   - 发件人名称，例如 `云羲AI`
   - 发件邮箱，例如 `noreply@example.com`

3. 登录规则
   - 邮箱不存在时是否自动注册
   - 验证码有效期，建议 5 分钟
   - 重新发送间隔，建议 60 秒
   - 单邮箱每日发送上限，建议 20 次
   - 单 IP 每小时发送上限，建议 30 次

4. 用户字段
   - `sys_user` 增加 `email VARCHAR(100) NULL`
   - 增加唯一索引 `uk_email`
   - 管理后台用户管理同步展示邮箱字段

## 数据库设计

### sys_user 增加字段

```sql
ALTER TABLE sys_user ADD COLUMN email VARCHAR(100) NULL COMMENT '邮箱';
ALTER TABLE sys_user ADD UNIQUE KEY uk_email (email);
```

### 邮箱验证码表

```sql
CREATE TABLE IF NOT EXISTS email_verify_code (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  email VARCHAR(100) NOT NULL,
  code_hash VARCHAR(255) NOT NULL,
  scene VARCHAR(30) NOT NULL,
  expires_at DATETIME NOT NULL,
  used TINYINT NOT NULL DEFAULT 0,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_email_scene_created (email, scene, created_at),
  KEY idx_expires_at (expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

## 后端接口设计

### 发送验证码

`POST /api/auth/email-code/send`

请求：

```json
{
  "email": "user@example.com",
  "scene": "LOGIN"
}
```

响应：

```json
{
  "code": 0,
  "message": "success",
  "data": null
}
```

### 邮箱验证码登录

`POST /api/auth/email-code/login`

请求：

```json
{
  "email": "user@example.com",
  "code": "123456"
}
```

响应沿用当前登录响应：

```json
{
  "token": "...",
  "user": {
    "id": 1,
    "username": "user@example.com",
    "email": "user@example.com"
  }
}
```

## 配置项

建议通过环境变量配置，不写入代码：

```yaml
yunxi:
  mail:
    host: ${YUNXI_MAIL_HOST:}
    port: ${YUNXI_MAIL_PORT:465}
    username: ${YUNXI_MAIL_USERNAME:}
    password: ${YUNXI_MAIL_PASSWORD:}
    from-name: ${YUNXI_MAIL_FROM_NAME:云羲AI}
    from-email: ${YUNXI_MAIL_FROM_EMAIL:}
    ssl-enabled: ${YUNXI_MAIL_SSL_ENABLED:true}
```

## 前端改造

1. 登录页增加登录方式切换：
   - 账号密码登录
   - 邮箱验证码登录

2. 邮箱验证码登录表单：
   - 邮箱输入框
   - 验证码输入框
   - 发送验证码按钮，60 秒倒计时
   - 登录按钮

3. 登录成功后复用现有 `authStore.setSession`

## 安全策略

- 验证码只保存 hash，不保存明文
- 验证码使用后立即置为 `used = 1`
- 验证码错误次数达到阈值后临时锁定
- 发送接口加邮箱维度和 IP 维度限流
- 邮件内容不包含敏感信息

## 实施顺序

1. 增加数据库字段和验证码表
2. 增加邮件配置和 SMTP 发送服务
3. 增加验证码生成、存储、校验服务
4. 增加发送验证码和邮箱登录接口
5. 改造登录页
6. 管理后台用户管理增加邮箱字段
7. 补充测试和发送失败提示
