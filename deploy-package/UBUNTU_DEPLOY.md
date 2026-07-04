# 云羲 AI Ubuntu 部署教程

本文假设部署到公网服务器 `47.96.123.150`，用户端访问 `/`，管理员后台访问 `/admin/`，后端接口访问 `/api/`。

## 1. 上传部署包

将本目录里的文件上传到 Ubuntu 服务器，例如上传到 `/tmp/yunxi-deploy/`：

```bash
mkdir -p /tmp/yunxi-deploy
```

需要上传的文件：

```text
frontend-dist.zip
admin-dist.zip
yunxi-ai-backend-0.0.1-SNAPSHOT.jar
yunxi_ai_full_20260602_171444.sql
schema.sql
seed.sql
```

推荐优先导入完整备份 `yunxi_ai_full_20260602_171444.sql`。`schema.sql` 和 `seed.sql` 作为备用。

## 2. 安装基础环境

```bash
sudo apt update
sudo apt install -y nginx mysql-server unzip curl
```

安装 Java。优先使用 Java 8，如果系统源没有 Java 8，可以用 Java 11：

```bash
sudo apt install -y openjdk-8-jre
```

如果上面提示找不到软件包：

```bash
sudo apt install -y openjdk-11-jre
```

检查版本：

```bash
java -version
mysql --version
nginx -v
```

## 3. 初始化 MySQL 数据库

进入 MySQL：

```bash
sudo mysql
```

执行以下 SQL，请把密码改成你自己的强密码：

```sql
CREATE DATABASE IF NOT EXISTS yunxi_ai DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'yunxi'@'localhost' IDENTIFIED BY '请改成你的数据库密码';
GRANT ALL PRIVILEGES ON yunxi_ai.* TO 'yunxi'@'localhost';
FLUSH PRIVILEGES;
EXIT;
```

推荐导入完整备份：

```bash
mysql -uyunxi -p yunxi_ai < /tmp/yunxi-deploy/yunxi_ai_full_20260602_171444.sql
```

如果不用完整备份，也可以按顺序导入结构和初始数据：

```bash
mysql -uyunxi -p yunxi_ai < /tmp/yunxi-deploy/schema.sql
mysql -uyunxi -p yunxi_ai < /tmp/yunxi-deploy/seed.sql
```

## 4. 安装项目文件

创建目录：

```bash
sudo mkdir -p /opt/yunxi/backend /opt/yunxi/frontend /opt/yunxi/admin
```

解压前端：

```bash
sudo unzip -o /tmp/yunxi-deploy/frontend-dist.zip -d /opt/yunxi/frontend
sudo unzip -o /tmp/yunxi-deploy/admin-dist.zip -d /opt/yunxi/admin
```

复制后端 jar：

```bash
sudo cp /tmp/yunxi-deploy/yunxi-ai-backend-0.0.1-SNAPSHOT.jar /opt/yunxi/backend/
```

授权：

```bash
sudo chown -R www-data:www-data /opt/yunxi/frontend /opt/yunxi/admin
sudo chmod -R 755 /opt/yunxi
```

## 5. 先手动测试后端

请把数据库密码替换成你自己的：

```bash
cd /opt/yunxi/backend
java -jar yunxi-ai-backend-0.0.1-SNAPSHOT.jar \
  --spring.datasource.url='jdbc:mysql://127.0.0.1:3306/yunxi_ai?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai' \
  --spring.datasource.username='yunxi' \
  --spring.datasource.password='请改成你的数据库密码'
```

新开一个 SSH 窗口测试：

```bash
curl http://127.0.0.1:8080/api/auth/captcha
```

能返回 JSON 就说明后端正常。然后回到运行 jar 的窗口，按 `Ctrl+C` 停掉。

## 6. 配置后端 systemd 开机自启

创建服务文件：

```bash
sudo nano /etc/systemd/system/yunxi-backend.service
```

写入内容，请替换数据库密码：

```ini
[Unit]
Description=Yunxi AI Backend
After=network.target mysql.service

[Service]
WorkingDirectory=/opt/yunxi/backend
ExecStart=/usr/bin/java -jar /opt/yunxi/backend/yunxi-ai-backend-0.0.1-SNAPSHOT.jar --spring.datasource.url=jdbc:mysql://127.0.0.1:3306/yunxi_ai?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai --spring.datasource.username=yunxi --spring.datasource.password=请改成你的数据库密码
Restart=always
RestartSec=5

[Install]
WantedBy=multi-user.target
```

启动服务：

```bash
sudo systemctl daemon-reload
sudo systemctl enable yunxi-backend
sudo systemctl start yunxi-backend
sudo systemctl status yunxi-backend
```

查看日志：

```bash
sudo journalctl -u yunxi-backend -f
```

## 7. 配置 Nginx

创建站点配置：

```bash
sudo nano /etc/nginx/sites-available/yunxi
```

写入：

```nginx
server {
    listen 80;
    server_name 47.96.123.150;

    root /opt/yunxi/frontend;
    index index.html;

    location / {
        try_files $uri $uri/ /index.html;
    }

    location /admin/ {
        alias /opt/yunxi/admin/;
        try_files $uri $uri/ /admin/index.html;
    }

    location /api/ {
        proxy_pass http://127.0.0.1:8080/api/;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }

    location /uploads/ {
        proxy_pass http://127.0.0.1:8080/uploads/;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
}
```

启用站点：

```bash
sudo ln -sf /etc/nginx/sites-available/yunxi /etc/nginx/sites-enabled/yunxi
sudo nginx -t
sudo systemctl reload nginx
```

如果默认站点占用首页，可以删除默认站点：

```bash
sudo rm -f /etc/nginx/sites-enabled/default
sudo nginx -t
sudo systemctl reload nginx
```

## 8. 开放云服务器端口

在阿里云安全组开放：

```text
80
443 如果后续配置 HTTPS
```

不建议开放 `8080`，后端只给 Nginx 本机反向代理访问即可。

如果 Ubuntu 开了防火墙：

```bash
sudo ufw allow 80/tcp
sudo ufw allow 443/tcp
sudo ufw status
```

## 9. 验证访问

接口：

```bash
curl http://47.96.123.150/api/auth/captcha
```

浏览器访问：

```text
http://47.96.123.150/
http://47.96.123.150/admin/
```

## 10. 常见问题

后端起不来：

```bash
sudo journalctl -u yunxi-backend -n 100 --no-pager
```

检查 MySQL 是否启动：

```bash
sudo systemctl status mysql
```

检查 8080 是否监听：

```bash
curl http://127.0.0.1:8080/api/auth/captcha
```

前端能打开但接口失败：

```bash
curl http://47.96.123.150/api/auth/captcha
sudo nginx -t
sudo journalctl -u nginx -n 50 --no-pager
```

后台刷新 404：

确认 Nginx 里有：

```nginx
location /admin/ {
    alias /opt/yunxi/admin/;
    try_files $uri $uri/ /admin/index.html;
}
```
