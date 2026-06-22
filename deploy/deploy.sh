#!/bin/bash
# YunxiOne Deployment Script
# Run this on the server: bash /opt/yunxi-one/deploy.sh

set -e

APP_DIR="/opt/yunxi-one"
NGINX_CONF_DIR="/etc/nginx/conf.d"
NGINX_SNIPPET_DIR="/etc/nginx/snippets"

echo "=== YunxiOne Deployment ==="

if [ ! -s "$APP_DIR/env" ]; then
    echo "ERROR: $APP_DIR/env is missing or empty. Create it on the server from env.example."
    exit 1
fi
chmod 600 "$APP_DIR/env"

# 1. Install Java 17 if not present
if ! command -v java &> /dev/null; then
    echo "[1/6] Installing Java 17..."
    apt-get update -qq
    apt-get install -y -qq openjdk-17-jre-headless
else
    echo "[1/6] Java already installed: $(java -version 2>&1 | head -1)"
fi

# 2. Install Nginx if not present
if ! command -v nginx &> /dev/null; then
    echo "[2/6] Installing Nginx..."
    apt-get install -y -qq nginx
else
    echo "[2/6] Nginx already installed"
fi

# 3. Install Redis if not present
if ! command -v redis-server &> /dev/null; then
    echo "[3/6] Installing Redis..."
    apt-get install -y -qq redis-server
    systemctl enable redis-server
    systemctl start redis-server
else
    echo "[3/6] Redis already installed"
    systemctl start redis-server 2>/dev/null || true
fi

# 4. Setup Nginx
echo "[4/6] Configuring Nginx..."
mkdir -p "$NGINX_SNIPPET_DIR"
# Only copy Nginx configs if they do not already exist (preserve manual edits on server)
[ -f "$NGINX_SNIPPET_DIR/yunxi-security-headers.inc" ] || cp "$APP_DIR/nginx/security-headers.inc" "$NGINX_SNIPPET_DIR/yunxi-security-headers.inc"
[ -f "$NGINX_CONF_DIR/rate-limit-zones.conf" ] || cp "$APP_DIR/nginx/rate-limit-zones.conf" "$NGINX_CONF_DIR/00-yunxi-rate-limit-zones.conf"
[ -f "$NGINX_CONF_DIR/niuma.tech.conf" ] || cp "$APP_DIR/nginx/niuma.tech.conf" "$NGINX_CONF_DIR/"
[ -f "$NGINX_CONF_DIR/admin.niuma.tech.conf" ] || cp "$APP_DIR/nginx/admin.niuma.tech.conf" "$NGINX_CONF_DIR/"
# Remove default site and old sites-enabled config if exists
rm -f "$NGINX_CONF_DIR/default.conf" 2>/dev/null || true
rm -f /etc/nginx/sites-enabled/yunxi 2>/dev/null || true

# Write default server block (reject unknown Host) and HTTP redirect
cat > "$NGINX_CONF_DIR/00-yunxi-default.conf" << 'EOF'
# Reject requests with unknown Host header
server {
    listen 80 default_server;
    listen 443 ssl default_server;
    server_tokens off;
    ssl_certificate /etc/letsencrypt/live/niuma.tech/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/niuma.tech/privkey.pem;
    return 444;
}

# HTTP → HTTPS redirect for known domains
server {
    listen 80;
    server_name niuma.tech www.niuma.tech admin.niuma.tech;
    return 301 https://$host$request_uri;
}
EOF

nginx -t && systemctl reload nginx
echo "  Nginx configured and reloaded."

# Ensure uploads directory exists
mkdir -p "$APP_DIR/uploads/avatars"

# 5. Setup systemd service
echo "[5/6] Setting up systemd service..."
cp "$APP_DIR/yunxi-one.service" /etc/systemd/system/
systemctl daemon-reload
systemctl enable yunxi-one
echo "  Service enabled. Starting..."

# 6. Start service
echo "[6/6] Starting YunxiOne..."
systemctl restart yunxi-one
sleep 5
if systemctl is-active --quiet yunxi-one; then
    echo "=== Deployment successful! ==="
    echo "  Backend:  http://localhost:8080"
    echo "  Frontend: https://niuma.tech"
    echo "  Admin:    https://admin.niuma.tech"
    echo ""
    echo "  Check logs: journalctl -u yunxi-one -f"
else
    echo "=== Service failed to start. Check logs: ==="
    echo "  journalctl -u yunxi-one -n 50 --no-pager"
    exit 1
fi
