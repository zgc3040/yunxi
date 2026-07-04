# Yunxi AI Frontend

Vue 3 + Vite 前端工程。

当前已完成内容：

- Vue 3 工程骨架
- Vue Router 路由
- Pinia 登录状态存储
- Axios API 封装
- 移动端基础布局
- 首页、模板页、我的页、生成页、历史页占位页面
- 首页移动端 UI：Banner、教程入口、核心工具卡片、文案工具分组、生成记录入口
- 底部导航 CSS 图标和当前页高亮
- 登录页、注册页用户名模式 UI
- 生成页动态表单 UI：根据工具 `inputSchema` 渲染输入框、下拉框、文本域和结果区
- 生成页接口接入：调用 `/api/ai/generate`，展示生成内容并跳转历史详情
- 模板页接口接入和 UI：搜索、分组、两列模板卡片、未登录跳转登录
- 历史页接口接入：历史列表、详情查看、删除记录、分页加载更多
- 我的页接口接入：未登录态、登录用户信息、会员卡、代理卡、菜单、退出登录
- 路由守卫：游客默认进入首页，使用工具或历史页时再跳登录

登录注册说明：

- 当前不使用手机号和短信验证码。
- 登录页使用用户名、图形验证码、密码。
- 注册页使用用户名、图形验证码、密码、确认密码。
- 已接入 `/api/auth/captcha`、`/api/auth/login` 和 `/api/auth/register`。
- 从首页或模板页点击工具时，如果未登录，会进入 `/login?redirect=...`，登录后回到原工具页。

启动：

```bash
npm install
npm run dev
```

构建：

```bash
npm run build
```

开发服务默认地址：

```text
http://localhost:5173
```

后端 API 代理：

```text
/api -> http://localhost:8080
```
