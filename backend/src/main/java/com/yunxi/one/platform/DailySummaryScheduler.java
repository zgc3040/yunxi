package com.yunxi.one.platform;

import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

@Component
public class DailySummaryScheduler {

    private static final Logger log = LoggerFactory.getLogger(DailySummaryScheduler.class);

    private final JdbcTemplate jdbcTemplate;
    private final MailService mailService;
    private final AdminPlatformConfigService configService;

    public DailySummaryScheduler(JdbcTemplate jdbcTemplate, MailService mailService,
                                  AdminPlatformConfigService configService) {
        this.jdbcTemplate = jdbcTemplate;
        this.mailService = mailService;
        this.configService = configService;
    }

    @Scheduled(fixedDelay = 60000)
    public void checkAndSend() {
        try {
            String enabled = configService.findConfigValue("mail", "dailySummaryEnabled").orElse("true");
            if (!"true".equalsIgnoreCase(enabled)) return;

            String timeStr = configService.findConfigValue("mail", "dailySummaryTime").orElse("09:00");
            LocalTime targetTime;
            try {
                targetTime = LocalTime.parse(timeStr, DateTimeFormatter.ofPattern("HH:mm"));
            } catch (Exception e) {
                targetTime = LocalTime.of(9, 0);
            }

            LocalTime now = LocalTime.now();
            if (now.isBefore(targetTime) || now.isAfter(targetTime.plusMinutes(1))) return;

            // 用 DB 检查今天是否已发送（防重启丢失）
            String today = LocalDate.now().toString();
            String lastSent = configService.findConfigValue("mail", "_lastSummaryDate").orElse("");
            if (today.equals(lastSent)) return;

            // 标记为已发送（先标记，失败了也不重试，避免重复）
            saveConfigValue("_lastSummaryDate", today);

            sendDailySummary();
        } catch (Exception e) {
            log.warn("Failed to check daily summary schedule: {}", e.getMessage());
        }
    }

    private void sendDailySummary() {
        try {
            LocalDateTime startOfDay = LocalDate.now().atStartOfDay();

            // 合并为单个查询减少 DB 往返
            var stats = jdbcTemplate.queryForMap(
                    "SELECT " +
                    "(SELECT COUNT(*) FROM sys_user WHERE created_at >= ?) AS new_users, " +
                    "(SELECT COUNT(DISTINCT user_id) FROM chat_context WHERE updated_at >= ?) AS active_users, " +
                    "(SELECT COUNT(*) FROM error_log WHERE created_at >= ?) AS error_count, " +
                    "(SELECT COUNT(*) FROM subscription_order WHERE created_at >= ?) AS orders, " +
                    "(SELECT COALESCE(SUM(amount_cents), 0) FROM subscription_order WHERE status = 'PAID' AND paid_at >= ?) AS revenue_cents, " +
                    "(SELECT COUNT(*) FROM sys_user) AS total_users, " +
                    "(SELECT COUNT(*) FROM ip_ban WHERE status = 'ACTIVE') AS active_bans",
                    startOfDay, startOfDay, startOfDay, startOfDay, startOfDay);

            long revenueCents = ((Number) stats.get("revenue_cents")).longValue();
            String revenue = String.format("%.2f", revenueCents / 100.0);

            String body = String.join("\n",
                    "👥 用户数据:",
                    "  - 今日新增: " + stats.get("new_users") + " 人",
                    "  - 今日活跃: " + stats.get("active_users") + " 人",
                    "  - 总用户数: " + stats.get("total_users") + " 人",
                    "",
                    "💬 错误数据:",
                    "  - 今日错误: " + stats.get("error_count") + " 条",
                    "",
                    "💰 支付数据:",
                    "  - 今日订单: " + stats.get("orders") + " 笔",
                    "  - 今日收入: ¥" + revenue,
                    "",
                    "🛡️ 安全数据:",
                    "  - 活跃封禁: " + stats.get("active_bans") + " 个 IP"
            );

            mailService.sendDailySummary(body);
            log.info("Daily summary sent for {}", LocalDate.now());
        } catch (Exception e) {
            log.warn("Failed to send daily summary: {}", e.getMessage());
        }
    }

    private void saveConfigValue(String key, String value) {
        jdbcTemplate.update(
                "INSERT INTO platform_config (group_key, config_key, config_value) VALUES ('mail', ?, ?) " +
                "ON DUPLICATE KEY UPDATE config_value = VALUES(config_value)", key, value);
    }
}
