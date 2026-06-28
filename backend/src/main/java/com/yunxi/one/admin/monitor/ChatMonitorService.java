package com.yunxi.one.admin.monitor;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryUsage;
import java.lang.management.ThreadMXBean;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.*;

@Service
public class ChatMonitorService {

    private final JdbcTemplate jdbcTemplate;
    private final StringRedisTemplate redisTemplate;

    public ChatMonitorService(JdbcTemplate jdbcTemplate,
                               StringRedisTemplate redisTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.redisTemplate = redisTemplate;
    }

    public ChatMonitorStats getStats() {
        ChatMonitorStats stats = new ChatMonitorStats();
        OffsetDateTime todayStart = LocalDate.now().atStartOfDay().atOffset(OffsetDateTime.now().getOffset());

        // ── 第二梯队：服务质量 ──
        stats.aiSuccessRate = queryAiSuccessRate(todayStart);
        stats.topRoles = queryTopRoles(todayStart);
        stats.auditBlockCount = queryAuditBlockCount(todayStart);
        stats.avgPromptTokens = queryAvgTokens(todayStart, "prompt_tokens");
        stats.avgCompletionTokens = queryAvgTokens(todayStart, "completion_tokens");

        // ── 第三梯队：用户行为 ──
        stats.todayActiveUsers = queryTodayActiveUsers(todayStart);
        stats.todayMessageCount = queryTodayMessageCount(todayStart);
        stats.avgConversationRounds = queryAvgConversationRounds(todayStart);
        stats.stickerUsageRate = queryStickerUsageRate();
        stats.memoryCount = queryMemoryCount();
        stats.todayActiveMessageSent = queryTodayActiveMessageSent(todayStart);

        // ── 第四梯队：技术指标 ──
        stats.tokenTrendHourly = queryTokenTrendHourly(todayStart);
        stats.userTrendDaily = queryUserTrendDaily();
        stats.orderTrendDaily = queryOrderTrendDaily();
        stats.jvmStats = getJvmStats();
        stats.redisStats = getRedisStats();
        stats.errorCountToday = queryErrorCountToday(todayStart);
        stats.recentErrors = queryRecentErrors();

        return stats;
    }

    // ── 服务质量 ──

    private double queryAiSuccessRate(OffsetDateTime since) {
        try {
            Long success = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM chat_conversation_log WHERE created_at >= ?",
                    Long.class, since);
            Long failure = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM system_error_log WHERE source = 'ai' AND created_at >= ?",
                    Long.class, since);
            long total = (success == null ? 0 : success) + (failure == null ? 0 : failure);
            if (total == 0) return 100.0;
            return Math.round((success == null ? 0 : success) * 1000.0 / total) / 10.0;
        } catch (Exception e) {
            return 0;
        }
    }

    private List<RoleStat> queryTopRoles(OffsetDateTime since) {
        try {
            return jdbcTemplate.query("""
                    SELECT c.role_id, COALESCE(r.name, '未知角色') AS role_name, COUNT(*) AS msg_count
                    FROM chat_conversation_log c
                    LEFT JOIN ai_role r ON r.id = c.role_id
                    WHERE c.created_at >= ?
                    GROUP BY c.role_id, r.name
                    ORDER BY msg_count DESC
                    LIMIT 5
                    """, (rs, rowNum) -> new RoleStat(
                    rs.getLong("role_id"),
                    rs.getString("role_name"),
                    rs.getInt("msg_count")), since);
        } catch (Exception e) {
            return List.of();
        }
    }

    private int queryAuditBlockCount(OffsetDateTime since) {
        try {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM content_audit_log WHERE audit_result = 'BLOCK' AND created_at >= ?",
                    Integer.class, since);
            return count == null ? 0 : count;
        } catch (Exception e) {
            return 0;
        }
    }

    private int queryAvgTokens(OffsetDateTime since, String column) {
        try {
            Double avg = jdbcTemplate.queryForObject(
                    "SELECT AVG(" + column + ") FROM chat_token_bill WHERE created_at >= ?",
                    Double.class, since);
            return avg == null ? 0 : avg.intValue();
        } catch (Exception e) {
            return 0;
        }
    }

    // ── 用户行为 ──

    private int queryTodayActiveUsers(OffsetDateTime since) {
        try {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(DISTINCT user_id) FROM chat_conversation_log WHERE created_at >= ?",
                    Integer.class, since);
            return count == null ? 0 : count;
        } catch (Exception e) {
            return 0;
        }
    }

    private int queryTodayMessageCount(OffsetDateTime since) {
        try {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM chat_conversation_log WHERE created_at >= ?",
                    Integer.class, since);
            return count == null ? 0 : count;
        } catch (Exception e) {
            return 0;
        }
    }

    private double queryAvgConversationRounds(OffsetDateTime since) {
        try {
            // 每个用户+角色组合的消息数 / 2 = 轮数，再取平均
            Double avg = jdbcTemplate.queryForObject("""
                    SELECT AVG(round_count) FROM (
                        SELECT user_id, role_id, COUNT(*) / 2.0 AS round_count
                        FROM chat_conversation_log
                        WHERE created_at >= ?
                        GROUP BY user_id, role_id
                    ) t
                    """, Double.class, since);
            return avg == null ? 0 : Math.round(avg * 10.0) / 10.0;
        } catch (Exception e) {
            return 0;
        }
    }

    private double queryStickerUsageRate() {
        try {
            Long total = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM sys_user WHERE role = 'USER'", Long.class);
            Long withSticker = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM sys_user WHERE role = 'USER' AND sticker_enabled = 1", Long.class);
            if (total == null || total == 0) return 0;
            double rate = (withSticker == null ? 0 : withSticker) * 100.0 / total;
            return Math.round(rate * 10.0) / 10.0;
        } catch (Exception e) {
            return 0;
        }
    }

    private int queryMemoryCount() {
        try {
            Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM chat_memory", Integer.class);
            return count == null ? 0 : count;
        } catch (Exception e) {
            return 0;
        }
    }

    private int queryTodayActiveMessageSent(OffsetDateTime since) {
        try {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM chat_conversation_log WHERE user_message LIKE '%用户长时间未发送消息%' AND created_at >= ?",
                    Integer.class, since);
            return count == null ? 0 : count;
        } catch (Exception e) {
            return 0;
        }
    }

    // ── 技术指标 ──

    private List<TokenTrendPoint> queryTokenTrendHourly(OffsetDateTime since) {
        try {
            return jdbcTemplate.query("""
                    SELECT HOUR(created_at) AS h, SUM(total_tokens) AS total
                    FROM chat_token_bill
                    WHERE created_at >= ?
                    GROUP BY HOUR(created_at)
                    ORDER BY h
                    """, (rs, rowNum) -> new TokenTrendPoint(
                    rs.getInt("h"), rs.getLong("total")), since);
        } catch (Exception e) {
            return List.of();
        }
    }

    private List<UserTrendPoint> queryUserTrendDaily() {
        try {
            return jdbcTemplate.query("""
                    SELECT DATE(created_at) AS date, COUNT(*) AS count
                    FROM user_account
                    WHERE created_at >= DATE_SUB(CURDATE(), INTERVAL 7 DAY)
                    GROUP BY DATE(created_at)
                    ORDER BY date
                    """, (rs, rowNum) -> new UserTrendPoint(
                    rs.getString("date"), rs.getInt("count")));
        } catch (Exception e) {
            return List.of();
        }
    }

    private List<OrderTrendPoint> queryOrderTrendDaily() {
        try {
            return jdbcTemplate.query("""
                    SELECT DATE(create_time) AS date, COUNT(*) AS orders, COALESCE(SUM(amount), 0) AS revenue
                    FROM subscription_order
                    WHERE create_time >= DATE_SUB(CURDATE(), INTERVAL 7 DAY) AND pay_status = 'PAID'
                    GROUP BY DATE(create_time)
                    ORDER BY date
                    """, (rs, rowNum) -> new OrderTrendPoint(
                    rs.getString("date"), rs.getInt("orders"), rs.getBigDecimal("revenue")));
        } catch (Exception e) {
            return List.of();
        }
    }

    private JvmStats getJvmStats() {
        JvmStats stats = new JvmStats();
        MemoryUsage heap = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();
        stats.heapUsedMB = heap.getUsed() / (1024 * 1024);
        stats.heapMaxMB = heap.getMax() / (1024 * 1024);
        stats.heapUsagePercent = heap.getMax() > 0 ? (int) (heap.getUsed() * 100 / heap.getMax()) : 0;
        ThreadMXBean threadMXBean = ManagementFactory.getThreadMXBean();
        stats.threadCount = threadMXBean.getThreadCount();
        stats.peakThreadCount = threadMXBean.getPeakThreadCount();
        stats.jvmUptimeMinutes = ManagementFactory.getRuntimeMXBean().getUptime() / 60000;
        return stats;
    }

    private RedisStats getRedisStats() {
        RedisStats stats = new RedisStats();
        try {
            redisTemplate.execute((org.springframework.data.redis.core.RedisCallback<Void>) connection -> {
                var clients = connection.info("clients");
                if (clients != null) {
                    String connected = clients.getProperty("connected_clients");
                    String blocked = clients.getProperty("blocked_clients");
                    stats.connectedClients = connected == null ? 0 : Integer.parseInt(connected.trim());
                    stats.blockedClients = blocked == null ? 0 : Integer.parseInt(blocked.trim());
                }
                var memory = connection.info("memory");
                if (memory != null) {
                    String usedMem = memory.getProperty("used_memory_human");
                    stats.usedMemory = usedMem == null ? "N/A" : usedMem.trim();
                }
                return null;
            });
        } catch (Exception e) {
            stats.connectedClients = -1;
            stats.usedMemory = "连接失败";
        }
        return stats;
    }

    private int queryErrorCountToday(OffsetDateTime since) {
        try {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM system_error_log WHERE created_at >= ?",
                    Integer.class, since);
            return count == null ? 0 : count;
        } catch (Exception e) {
            return 0;
        }
    }

    private List<ErrorLog> queryRecentErrors() {
        try {
            return jdbcTemplate.query("""
                    SELECT id, error_type, message, created_at
                    FROM system_error_log
                    ORDER BY id DESC
                    LIMIT 10
                    """, (rs, rowNum) -> new ErrorLog(
                    rs.getLong("id"),
                    rs.getString("error_type"),
                    rs.getString("message"),
                    rs.getTimestamp("created_at") == null ? null :
                            rs.getTimestamp("created_at").toLocalDateTime().toString().substring(0, 19)));
        } catch (Exception e) {
            return List.of();
        }
    }

    // ── DTO ──

    public static class ChatMonitorStats {
        public double aiSuccessRate;
        public List<RoleStat> topRoles;
        public int auditBlockCount;
        public int avgPromptTokens;
        public int avgCompletionTokens;
        public int todayActiveUsers;
        public int todayMessageCount;
        public double avgConversationRounds;
        public double stickerUsageRate;
        public int memoryCount;
        public int todayActiveMessageSent;
        public List<TokenTrendPoint> tokenTrendHourly;
        public List<UserTrendPoint> userTrendDaily;
        public List<OrderTrendPoint> orderTrendDaily;
        public JvmStats jvmStats;
        public RedisStats redisStats;
        public int errorCountToday;
        public List<ErrorLog> recentErrors;
    }

    public static class RoleStat {
        public long roleId;
        public String roleName;
        public int messageCount;
        public RoleStat(long roleId, String roleName, int messageCount) {
            this.roleId = roleId;
            this.roleName = roleName;
            this.messageCount = messageCount;
        }
    }

    public static class TokenTrendPoint {
        public int hour;
        public long totalTokens;
        public TokenTrendPoint(int hour, long totalTokens) {
            this.hour = hour;
            this.totalTokens = totalTokens;
        }
    }

    public static class UserTrendPoint {
        public String date;
        public int count;
        public UserTrendPoint(String date, int count) {
            this.date = date;
            this.count = count;
        }
    }

    public static class OrderTrendPoint {
        public String date;
        public int orders;
        public BigDecimal revenue;
        public OrderTrendPoint(String date, int orders, BigDecimal revenue) {
            this.date = date;
            this.orders = orders;
            this.revenue = revenue;
        }
    }

    public static class JvmStats {
        public long heapUsedMB;
        public long heapMaxMB;
        public int heapUsagePercent;
        public int threadCount;
        public int peakThreadCount;
        public long jvmUptimeMinutes;
    }

    public static class RedisStats {
        public int connectedClients;
        public int blockedClients;
        public String usedMemory;
    }

    public static class ErrorLog {
        public long id;
        public String errorType;
        public String errorMessage;
        public String createdAt;
        public ErrorLog(long id, String errorType, String errorMessage, String createdAt) {
            this.id = id;
            this.errorType = errorType;
            this.errorMessage = errorMessage;
            this.createdAt = createdAt;
        }
    }
}
