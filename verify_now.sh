#!/bin/bash
echo "=== 健康检查 ==="
curl -sk -o /dev/null -w "HTTP %{http_code}" http://127.0.0.1:8080/api/health
echo ""

echo ""
echo "=== Flyway 版本 ==="
mysql -h rm-bp165s6310igp92ey.mysql.rds.aliyuncs.com -u root -p'@Zsb200506' -D yunxi_one -e "SELECT version, success FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 3;" 2>&1

echo ""
echo "=== 所有角色 ==="
mysql -h rm-bp165s6310igp92ey.mysql.rds.aliyuncs.com -u root -p'@Zsb200506' -D yunxi_one -e "SELECT id, name, tags, status FROM ai_role ORDER BY sort_order, id;" 2>&1

echo ""
echo "=== 公开角色 API ==="
curl -sk http://127.0.0.1:8080/api/user/roles 2>&1 | python3 -m json.tool 2>/dev/null | grep -E '"name"|"id"' | head -12

echo ""
echo "=== 前端标题 ==="
curl -sk https://niuma.tech/ | grep -o '<title>[^<]*</title>' 2>/dev/null
curl -sk https://admin.niuma.tech/ | grep -o '<title>[^<]*</title>' 2>/dev/null