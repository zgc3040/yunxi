package com.yunxi.one.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class IpBanService {

    private static final Logger log = LoggerFactory.getLogger(IpBanService.class);
    private static final String BAN_KEY_PREFIX = "yunxi:ip-ban:";
    private static final String VIOLATION_KEY_PREFIX = "yunxi:ip-violation:";

    // Auto-ban thresholds
    private static final int VIOLATION_THRESHOLD = 5;        // 5 次违规触发封禁
    private static final int VIOLATION_WINDOW_MINUTES = 10;  // 10 分钟窗口
    private static final Duration[] BAN_DURATIONS = {
            Duration.ofHours(24),      // 第1次: 24小时
            Duration.ofDays(7),        // 第2次: 7天
            Duration.ofDays(36500),    // 第3次+: 永久(100年)
    };

    private final StringRedisTemplate redisTemplate;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;
    private final ConcurrentHashMap<String, String> localBanCache = new ConcurrentHashMap<>();

    public IpBanService(StringRedisTemplate redisTemplate, JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    /**
     * 检查 IP 是否被封禁
     */
    public boolean isBanned(String ip) {
        try {
            String json = redisTemplate.opsForValue().get(BAN_KEY_PREFIX + ip);
            if (json != null) {
                return true;
            }
        } catch (RuntimeException e) {
            // Redis 不可用，检查本地缓存
            return localBanCache.containsKey(ip);
        }
        return false;
    }

    /**
     * 获取封禁信息
     */
    public Map<String, Object> getBanInfo(String ip) {
        try {
            String json = redisTemplate.opsForValue().get(BAN_KEY_PREFIX + ip);
            if (json != null) {
                return objectMapper.readValue(json, Map.class);
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    /**
     * 限流拦截器调用：记录一次违规，检查是否需要自动封禁
     */
    public void recordViolationAndMaybeAutoBan(String ip) {
        try {
            String key = VIOLATION_KEY_PREFIX + ip;
            Long count = redisTemplate.opsForValue().increment(key);
            if (count != null && count == 1) {
                redisTemplate.expire(key, Duration.ofMinutes(VIOLATION_WINDOW_MINUTES));
            }
            if (count != null && count >= VIOLATION_THRESHOLD) {
                autoBan(ip);
                // 清除违规计数
                redisTemplate.delete(key);
            }
        } catch (RuntimeException e) {
            log.warn("Failed to record violation for IP {}: {}", ip, e.getMessage());
        }
    }

    /**
     * 自动封禁 IP（根据历史封禁次数决定封禁时长）
     */
    private void autoBan(String ip) {
        // 查询该 IP 历史封禁次数
        int historicalBanCount = countHistoricalBans(ip);
        int newBanCount = historicalBanCount + 1;

        // 决定封禁时长
        int durationIndex = Math.min(newBanCount - 1, BAN_DURATIONS.length - 1);
        Duration duration = BAN_DURATIONS[durationIndex];
        boolean permanent = duration.toDays() >= 36500;

        LocalDateTime expiresAt = permanent ? null : LocalDateTime.now().plus(duration);
        String reason = permanent
                ? String.format("自动封禁(第%d次违规，永久封禁)", newBanCount)
                : String.format("自动封禁(第%d次违规，封禁%s)", newBanCount, formatDuration(duration));

        banIp(ip, "AUTO", reason, newBanCount, expiresAt, "system");
    }

    /**
     * 手动封禁 IP
     */
    public void manualBan(String ip, String reason, String adminName) {
        int historicalBanCount = countHistoricalBans(ip);
        banIp(ip, "MANUAL", reason, historicalBanCount + 1, null, adminName);
    }

    /**
     * 解封 IP
     */
    public void unban(String ip) {
        // 更新 DB
        jdbcTemplate.update(
                "UPDATE ip_ban SET status = 'UNBANNED' WHERE ip = ? AND status = 'ACTIVE'",
                ip
        );
        // 清除 Redis
        try {
            redisTemplate.delete(BAN_KEY_PREFIX + ip);
            redisTemplate.delete(VIOLATION_KEY_PREFIX + ip);
        } catch (RuntimeException e) {
            log.warn("Failed to clear Redis ban for IP {}: {}", ip, e.getMessage());
        }
        localBanCache.remove(ip);
    }

    /**
     * 查询封禁列表（分页）
     */
    public List<Map<String, Object>> listBans(int page, int pageSize) {
        int offset = (page - 1) * pageSize;
        return jdbcTemplate.queryForList(
                "SELECT id, ip, ban_type, reason, ban_count, expires_at, status, created_at, created_by " +
                        "FROM ip_ban ORDER BY id DESC LIMIT ? OFFSET ?",
                pageSize, offset
        );
    }

    /**
     * 查询封禁总数
     */
    public long countBans() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM ip_ban", Long.class);
        return count != null ? count : 0;
    }

    /**
     * 查询某个 IP 的封禁记录
     */
    public List<Map<String, Object>> listBansByIp(String ip) {
        return jdbcTemplate.queryForList(
                "SELECT id, ip, ban_type, reason, ban_count, expires_at, status, created_at, created_by " +
                        "FROM ip_ban WHERE ip = ? ORDER BY id DESC",
                ip
        );
    }

    /**
     * 查询当前生效中的封禁数量
     */
    public long countActiveBans() {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM ip_ban WHERE status = 'ACTIVE'", Long.class);
        return count != null ? count : 0;
    }

    // ─── 内部方法 ──────────────────────────────────────

    private void banIp(String ip, String banType, String reason, int banCount,
                       LocalDateTime expiresAt, String createdBy) {
        // 写入 DB
        jdbcTemplate.update(
                "INSERT INTO ip_ban (ip, ban_type, reason, ban_count, expires_at, status, created_at, created_by) " +
                        "VALUES (?, ?, ?, ?, ?, 'ACTIVE', NOW(), ?)",
                ip, banType, reason, banCount, expiresAt, createdBy
        );

        // 写入 Redis（热数据，拦截器快速查询）
        try {
            Map<String, Object> banInfo = new LinkedHashMap<>();
            banInfo.put("ip", ip);
            banInfo.put("banType", banType);
            banInfo.put("reason", reason);
            banInfo.put("banCount", banCount);
            banInfo.put("createdAt", System.currentTimeMillis());

            String json = objectMapper.writeValueAsString(banInfo);
            if (expiresAt != null) {
                long ttlMillis = Duration.between(LocalDateTime.now(), expiresAt).toMillis();
                if (ttlMillis > 0) {
                    redisTemplate.opsForValue().set(BAN_KEY_PREFIX + ip, json, Duration.ofMillis(ttlMillis));
                }
            } else {
                // 永久封禁，设置一个很长的 TTL（100年）
                redisTemplate.opsForValue().set(BAN_KEY_PREFIX + ip, json, Duration.ofDays(36500));
            }
        } catch (Exception e) {
            log.warn("Failed to set Redis ban for IP {}: {}", ip, e.getMessage());
            localBanCache.put(ip, reason);
        }

        log.info("IP banned: ip={}, type={}, reason={}, banCount={}, expiresAt={}",
                ip, banType, reason, banCount, expiresAt);
    }

    /**
     * 删除封禁记录（永久删除）
     */
    public void deleteBan(Long id) {
        jdbcTemplate.update("DELETE FROM ip_ban WHERE id = ?", id);
    }

    private int countHistoricalBans(String ip) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM ip_ban WHERE ip = ?", Long.class, ip);
        return count != null ? count.intValue() : 0;
    }

    private String formatDuration(Duration duration) {
        long hours = duration.toHours();
        if (hours >= 24) {
            long days = hours / 24;
            return days >= 365 ? "永久" : days + "天";
        }
        return hours + "小时";
    }
}
