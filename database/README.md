# Database Scripts

本目录是项目第一步“建库建表”的落地脚本。

执行顺序：

```bash
mysql -u root -p < database/schema.sql
mysql -u root -p < database/seed.sql
```

脚本说明：

- `schema.sql`: 创建 `yunxi_ai` 数据库和基础业务表
- `seed.sql`: 初始化工具分类、AI 工具、会员套餐、个人中心菜单

当前登录注册方案：

- 用户名 + 密码
- 密码保存为后端 BCrypt 哈希值
- 图形验证码保存在 Redis，不落 MySQL
- 手机号、微信 openId 只保留字段，MVP 阶段不作为登录方式
