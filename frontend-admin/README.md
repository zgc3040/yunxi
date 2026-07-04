# Yunxi AI Admin

云羲AI 管理后台，技术栈为 Vue 3 + Vite + Element Plus。

当前功能：

- 管理员登录
- 仪表盘统计
- 用户列表、新增、编辑、封禁/解封、删除
- AI 模型管理，支持维护 DeepSeek / Mock 模型配置
- AI 工具列表、新增、编辑、启停、删除、绑定模型
- AI 生成记录列表

默认管理员：

```text
账号：admin
密码：Admin@123
```

启动：

```bash
npm install
npm run dev
```

访问地址：

```text
http://localhost:5174/login
```

后端 API 代理：

```text
/api -> http://localhost:8080
```

