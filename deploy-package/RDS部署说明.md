# 云羲AI 后端连接阿里云 RDS 部署说明

本文档用于把后端数据库从本地 MySQL 切换到阿里云 RDS。

## 一、是否每次重启都要重新配置

如果只是临时执行下面这种命令启动：

```bash
java -jar yunxi-ai-backend-0.0.1-SNAPSHOT.jar --spring.datasource.url=...
```

那么每次手动启动都需要重新带上数据库参数。

如果把数据库参数写入 `systemd` 服务文件：

```bash
/etc/systemd/system/yunxi-backend.service
```

那么以后执行下面命令时，不需要重新配置：

```bash
sudo systemctl restart yunxi-backend
sudo reboot
```

系统会自动按服务文件里的配置启动后端。

## 二、RDS 信息

RDS 内网地址：

```txt
rm-bp165s6310igp92ey.mysql.rds.aliyuncs.com
```

数据库名：

```txt
yunxi_ai
```

数据库账号：

```txt
yunxi
```

数据库密码请使用你在阿里云 RDS 控制台设置的密码。

## 三、阿里云 RDS 前置配置

1. 确认 ECS 和 RDS 在同地域、同 VPC，或者网络可互通。
2. 在 RDS 创建数据库 `yunxi_ai`。
3. 在 RDS 创建账号 `yunxi`。
4. 授权 `yunxi` 访问 `yunxi_ai`。
5. 在 RDS 白名单或安全组中放行 ECS 内网 IP。

## 四、服务器测试 RDS 连接

登录服务器后执行：

```bash
mysql -h rm-bp165s6310igp92ey.mysql.rds.aliyuncs.com -P 3306 -u yunxi -p
```

输入 RDS 密码后，进入 MySQL 再执行：

```sql
SHOW DATABASES;
USE yunxi_ai;
SHOW TABLES;
```

如果能正常进入并查看数据库，说明 ECS 到 RDS 连接正常。

## 五、导入数据库

如果 RDS 是空库，需要导入完整 SQL 备份。

示例：

```bash
mysql -h rm-bp165s6310igp92ey.mysql.rds.aliyuncs.com -P 3306 -u yunxi -p yunxi_ai < /opt/yunxi/deploy-package/yunxi_ai_full.sql
```

如果只是更新结构，可以导入 `schema.sql`：

```bash
mysql -h rm-bp165s6310igp92ey.mysql.rds.aliyuncs.com -P 3306 -u yunxi -p yunxi_ai < /opt/yunxi/deploy-package/schema.sql
```

注意：不要替换 MySQL 物理文件，只使用 SQL 导入。

## 六、推荐方式：写入 systemd 服务

编辑服务文件：

```bash
sudo nano /etc/systemd/system/yunxi-backend.service
```

写入以下内容，请把 `你的RDS密码` 替换成真实密码：

```ini
[Unit]
Description=Yunxi AI Backend
After=network.target

[Service]
WorkingDirectory=/opt/yunxi/backend
ExecStart=/usr/bin/java -jar /opt/yunxi/backend/yunxi-ai-backend-0.0.1-SNAPSHOT.jar --spring.datasource.url=jdbc:mysql://rm-bp165s6310igp92ey.mysql.rds.aliyuncs.com:3306/yunxi_ai?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai --spring.datasource.username=yunxi --spring.datasource.password=你的RDS密码
Restart=always
RestartSec=5

[Install]
WantedBy=multi-user.target
```

保存后执行：

```bash
sudo systemctl daemon-reload
sudo systemctl enable yunxi-backend
sudo systemctl restart yunxi-backend
```

查看运行状态：

```bash
sudo systemctl status yunxi-backend
```

查看日志：

```bash
journalctl -u yunxi-backend -n 100 --no-pager
```

## 七、后续重启方式

重启后端：

```bash
sudo systemctl restart yunxi-backend
```

查看后端状态：

```bash
sudo systemctl status yunxi-backend
```

重启服务器后，后端会自动启动：

```bash
sudo reboot
```

## 八、常见问题

### 1. 连接不上 RDS

检查：

- ECS 和 RDS 是否同 VPC
- RDS 白名单是否放行 ECS 内网 IP
- RDS 安全组是否允许 3306
- 数据库账号密码是否正确

### 2. 后端启动失败

查看日志：

```bash
journalctl -u yunxi-backend -n 100 --no-pager
```

重点看是否出现：

- `Access denied`
- `Communications link failure`
- `Unknown database`

### 3. 数据库表不存在

说明数据库没有导入成功，重新导入 SQL：

```bash
mysql -h rm-bp165s6310igp92ey.mysql.rds.aliyuncs.com -P 3306 -u yunxi -p yunxi_ai < /opt/yunxi/deploy-package/yunxi_ai_full.sql
```
