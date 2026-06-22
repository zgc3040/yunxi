# SQL Files

This folder contains historical design files and standalone snapshots for review. Do not edit or run
`sql/migrations` as an application migration source.

The application migration source remains under:

```text
backend/src/main/resources/sql/migrations
```

Run all schema changes through Flyway from the backend directory:

```powershell
$env:DB_URL='jdbc:mysql://localhost:3306/yunxi_one?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai'
$env:DB_USERNAME='root'
$env:DB_PASSWORD='your-local-password'
cd backend
.\mvnw.cmd flyway:migrate
```
