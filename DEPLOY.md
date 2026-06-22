# YunxiOne 部署指南

## 一键部署流程

### 1. 本地打包（Windows PowerShell）

```powershell
cd d:\yunxi_one

# 停止本地后端
Get-Process java -ErrorAction SilentlyContinue | Stop-Process -Force

# 打包后端
cd backend
mvn clean package -DskipTests -q
cd ..

# 打包前端
cd frontend && npx vite build --mode production && cd ..
cd admin-frontend && npx vite build --mode production && cd ..

# 打包部署包
Remove-Item "d:\yunxi_one\deploy-staging\tmp" -Recurse -Force -ErrorAction SilentlyContinue
Remove-Item "d:\yunxi_one\deploy-package.tar.gz" -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Path "d:\yunxi_one\deploy-staging\tmp" -Force | Out-Null
Copy-Item "d:\yunxi_one\backend\target\yunxi-one-backend-0.0.1-SNAPSHOT.jar" -Destination "d:\yunxi_one\deploy-staging\tmp\yunxi-one-backend.jar" -Force
Copy-Item "d:\yunxi_one\frontend\dist" -Destination "d:\yunxi_one\deploy-staging\tmp\frontend" -Recurse -Force
Copy-Item "d:\yunxi_one\admin-frontend\dist" -Destination "d:\yunxi_one\deploy-staging\tmp\admin-frontend" -Recurse -Force
Copy-Item "d:\yunxi_one\deploy\deploy.sh" -Destination "d:\yunxi_one\deploy-staging\tmp\" -Force
Copy-Item "d:\yunxi_one\deploy\env.example" -Destination "d:\yunxi_one\deploy-staging\tmp\" -Force
Copy-Item "d:\yunxi_one\deploy\yunxi-one.service" -Destination "d:\yunxi_one\deploy-staging\tmp\" -Force
Copy-Item "d:\yunxi_one\deploy\nginx" -Destination "d:\yunxi_one\deploy-staging\tmp\" -Recurse -Force
tar -czf "d:\yunxi_one\deploy-package.tar.gz" -C "d:\yunxi_one\deploy-staging\tmp" .

echo "部署包已生成: d:\yunxi_one\deploy-package.tar.gz"
```

### 2. 上传并部署（一条命令）

```powershell
scp d:\yunxi_one\deploy-package.tar.gz root@47.96.123.150:/opt/yunxi-one/deploy-package.tar.gz ; ssh root@47.96.123.150 "cd /opt/yunxi-one && tar -xzf deploy-package.tar.gz && bash deploy.sh"
```

首次部署前需在服务器创建 env 文件：

```bash
ssh root@47.96.123.150 "cd /opt/yunxi-one && cp env.example env && chmod 600 env"
# 然后 SSH 登录编辑 env 填入真实密钥
```

### 4. 验证

```bash
# 检查后端状态
systemctl status yunxi-one
curl -s http://localhost:8080/api/health

# 查看日志
journalctl -u yunxi-one -f
```

---

## 服务器信息

| 项目 | 值 |
|------|-----|
| 服务器 | 47.96.123.150 |
| 用户端域名 | https://niuma.tech |
| 管理后台域名 | https://admin.niuma.tech |
| 后端端口 | 8080 |
| 数据库 | 阿里云 RDS MySQL |
| Redis | 本地 127.0.0.1:6379 |

## 部署包内容

| 文件 | 说明 |
|------|------|
| `yunxi-one-backend.jar` | 后端 JAR |
| `frontend/` | 用户端前端静态文件 |
| `admin-frontend/` | 管理后台前端静态文件 |
| `env.example` | 不含真实密钥的环境变量模板 |
| `yunxi-one.service` | systemd 服务文件 |
| `deploy.sh` | 部署脚本 |
| `nginx/` | Nginx 配置 |

## 注意事项

- 生产 `env` 仅保存在服务器 `/opt/yunxi-one/env`，权限必须为 `600`，部署包不会包含或覆盖它
- 仓库只提供 `deploy/env.example`；不得在该文件中填写真实密钥
- 部署脚本会自动重启后端服务
- 部署脚本会先执行 `nginx -t`，通过后才 reload Nginx
- 证书文件在 `/etc/nginx/ssl/` 下，不会被覆盖

## CDN 上线后安全校验

`niuma.tech` 使用 CDN，源站 Nginx 配置不会自动覆盖 CDN 控制台中的协议和缓存规则。每次更新入口页或安全头后需要：

1. 在 CDN 控制台启用 HTTP 到 HTTPS 的强制 301 跳转。
2. 对 `/` 和 `/index.html` 设置不缓存，并清理这两个地址的已有缓存。
3. 保留静态指纹资源 `/assets/*` 的长期缓存。
4. 确认 CDN 不删除源站的 CSP、HSTS、X-Content-Type-Options、Referrer-Policy 和 Permissions-Policy。
5. 执行以下只读验证：

```bash
curl -I http://niuma.tech/
curl -I https://niuma.tech/
curl -I https://niuma.tech/index.html
curl -I https://admin.niuma.tech/
```

预期：HTTP 返回 301；两个入口页包含 `Cache-Control: no-cache, no-store, must-revalidate` 和安全响应头。

部署脚本还会安装管理登录专用的 Nginx 限流区。可在服务器执行
`nginx -T | grep -E 'yunxi_auth_per_ip|yunxi-security-headers'`，确认实际加载的配置不是旧副本。

`deploy-staging` 当前仍引用生产域名，不得用它执行上传绕过、支付异常、并发、模糊测试或压力测试。建立独立预发布域名、数据库、Redis 和支付沙箱后再启用这些测试。
