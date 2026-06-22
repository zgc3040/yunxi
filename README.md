# Yunxi One

AI companion role platform. Users can log in with a phone verification code, choose or create an AI companion role, bind it to WeChat ClawBot with a one-time QR code, and consume quota through WeChat conversations.

## Project Structure

```text
.
├── backend   Spring Boot API service
├── frontend  Vue 3 user web app
├── admin-frontend  Vue 3 admin web app
└── docs      Product and development documentation
```

Development and release conventions are documented in [docs/maintenance.md](docs/maintenance.md).

The user app and admin app are intentionally separate projects. In production they can be deployed behind different domains:

```text
www.example.com    -> frontend
admin.example.com  -> admin-frontend
api.example.com    -> backend
```

## Local Requirements

- JDK 17
- Node.js 20+
- npm 10+
- MySQL 8
- Redis 7

This machine currently has both JDK 8 and JDK 17 installed. If `JAVA_HOME` points to JDK 8, run backend commands with:

```powershell
$env:JAVA_HOME='C:\Program Files\Eclipse Adoptium\jdk-17.0.11.9-hotspot'
$env:Path="$env:JAVA_HOME\bin;$env:Path"
```

## Backend

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Health check:

```text
GET http://localhost:8080/api/health
```

Current user APIs:

```text
POST /api/user/auth/sms-code
POST /api/user/auth/login
GET  /api/user/auth/me
GET  /api/user/roles
GET  /api/user/roles/my
GET  /api/user/roles/{roleId}
POST /api/user/roles/custom
PUT  /api/user/roles/custom/{roleId}
POST /api/user/roles/custom/{roleId}/submit-review
DEL  /api/user/roles/custom/{roleId}
GET  /api/user/quota
POST /api/user/bind/qrcode
GET  /api/user/bind/status
```

Current admin APIs:

```text
POST  /api/admin/auth/login
GET   /api/admin/auth/me
GET   /api/admin/roles
GET   /api/admin/roles/reviews
POST  /api/admin/roles
PUT   /api/admin/roles/{roleId}
PUT   /api/admin/roles/{roleId}/status
POST  /api/admin/roles/{roleId}/review
GET   /api/admin/users
POST  /api/admin/users/{userId}/quota-adjustments
GET   /api/admin/users/quota-adjustments
GET   /api/admin/users/quota-deductions
GET   /api/admin/logs/callbacks
```

Current OpenClaw APIs:

```text
POST /api/openclaw/context
POST /api/openclaw/callback/bind-success
POST /api/openclaw/callback/bind-message
POST /api/openclaw/callback/conversation-completed
POST /api/openclaw/callback/conversation-failed
```

Current OpenClaw mock APIs:

```text
POST /api/openclaw/mock/bind-success
POST /api/openclaw/mock/bind-message
```

OpenClaw callback APIs require HMAC-SHA256 signatures:

```text
X-OpenClaw-Timestamp: Unix timestamp seconds
X-OpenClaw-Nonce: one-time random string
X-OpenClaw-Signature: hex(HMAC_SHA256(OPENCLAW_CALLBACK_SECRET, timestamp + "." + nonce + "." + rawBody))
```

Local development can use `yunxi-openclaw-dev-secret`, but production must set a strong `OPENCLAW_CALLBACK_SECRET`.

### OpenClaw Weixin Bind Bridge

Website user binding now uses the OpenClaw Weixin QR login flow directly. Each user gets a fresh Weixin Claw login QR code:

```text
User page creates QR -> user scans and confirms in Weixin -> backend polls iLink QR status -> backend stores accountId/token/baseUrl for the current user and role
```

The older bind-code bridge is kept as a development fallback, but it is not the main user flow.

Run order for local development:

```powershell
openclaw start
cd backend
.\mvnw.cmd spring-boot:run
```

The bridge reads the local OpenClaw Weixin account from:

```text
%USERPROFILE%\.openclaw\openclaw-weixin
```

Optional environment variables:

```text
OPENCLAW_WEIXIN_HOME
OPENCLAW_WEIXIN_ACCOUNT_ID
BACKEND_BASE_URL
OPENCLAW_CALLBACK_SECRET
OPENCLAW_BIND_BRIDGE_STATE
```

## Frontend

```powershell
cd frontend
npm install
npm run dev
```

User app URL:

```text
http://localhost:5173
```

## Admin Frontend

```powershell
cd admin-frontend
npm install
npm run dev
```

Admin app URL:

```text
http://localhost:5174
```

The first administrator is bootstrapped only when the database has no administrator. Set the initial
credentials before that first startup (the password must contain at least 12 characters):

```powershell
$env:ADMIN_USERNAME='admin'
$env:ADMIN_PASSWORD='replace-with-a-strong-password'
```

After bootstrap, administrator credentials are stored as a BCrypt hash in `sys_user`. Changes made in
the admin console survive restarts and are not overwritten by these environment variables.

## Optional Local Services

If Docker is available, start MySQL and Redis with:

```powershell
$env:MYSQL_ROOT_PASSWORD='replace-with-a-local-root-password'
$env:MYSQL_PASSWORD='replace-with-a-local-app-password'
docker compose up -d
```

## Database Migration

The only authoritative schema migration directory is:

```text
backend/src/main/resources/sql/migrations
```

When MySQL is available, run Flyway with:

```powershell
$env:DB_URL='jdbc:mysql://localhost:3306/yunxi_one?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai'
$env:DB_USERNAME='root'
$env:DB_PASSWORD='your-local-password'
$env:ADMIN_PASSWORD='replace-with-a-strong-password'
cd backend
.\mvnw.cmd flyway:migrate
```

You can also start the backend with the MySQL profile:

```powershell
$env:DB_USERNAME='root'
$env:DB_PASSWORD='your-local-password'
$env:ADMIN_PASSWORD='replace-with-a-strong-password'
cd backend
java -jar target\yunxi-one-backend-0.0.1-SNAPSHOT.jar --spring.profiles.active=mysql
```
