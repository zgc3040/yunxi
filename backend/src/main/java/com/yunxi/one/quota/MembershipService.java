package com.yunxi.one.quota;

import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import com.yunxi.one.common.api.BusinessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

import static com.yunxi.one.common.util.DateTimeUtils.toOffsetDateTime;

@Service
public class MembershipService {

    private final JdbcTemplate jdbcTemplate;
    private final AdminPlatformConfigService platformConfigService;

    public MembershipService(JdbcTemplate jdbcTemplate, AdminPlatformConfigService platformConfigService) {
        this.jdbcTemplate = jdbcTemplate;
        this.platformConfigService = platformConfigService;
    }

    MembershipInfo findMembershipInfo(Long userId) {
        return jdbcTemplate.query("""
                SELECT COALESCE(mp.plan_name, o.package_type) AS membership_status,
                       o.expire_time, mp.id AS plan_id
                FROM user_order o
                LEFT JOIN membership_plan mp
                  ON mp.is_deleted = 0 AND (
                    (o.package_type REGEXP '^[0-9]+$' AND mp.id = CAST(o.package_type AS UNSIGNED))
                    OR mp.plan_name = o.package_type)
                WHERE o.user_id = ? AND o.pay_status = 'PAID' AND o.is_deleted = 0
                  AND (o.expire_time IS NULL OR o.expire_time > NOW(3))
                ORDER BY o.expire_time IS NULL DESC, o.expire_time DESC, o.id DESC
                LIMIT 1
                """, (rs, rowNum) -> new MembershipInfo(cleanStatus(rs.getString("membership_status")),
                toOffsetDateTime(rs.getTimestamp("expire_time")),
                rs.getObject("plan_id") != null ? rs.getLong("plan_id") : null), userId)
                .stream().findFirst().orElseGet(() -> new MembershipInfo("非会员", null, null));
    }

    public String getUserAllowedFeatures(Long userId) {
        String configured = jdbcTemplate.query("""
                SELECT mp.allowed_features
                FROM user_order o
                JOIN membership_plan mp ON mp.is_deleted = 0 AND (
                    (o.package_type REGEXP '^[0-9]+$' AND mp.id = CAST(o.package_type AS UNSIGNED))
                    OR mp.plan_name = o.package_type)
                WHERE o.user_id = ? AND o.pay_status = 'PAID' AND o.is_deleted = 0
                  AND (o.expire_time IS NULL OR o.expire_time > NOW(3))
                ORDER BY o.expire_time IS NULL DESC, o.expire_time DESC, o.id DESC
                LIMIT 1
                """, (rs, rowNum) -> rs.getString("allowed_features"), userId)
                .stream().findFirst().orElse(null);
        if (configured != null && !configured.isBlank()) {
            return configured;
        }
        return platformConfigService.findConfigValue("chat", "guestAllowedFeatures")
                .filter(value -> !value.isBlank()).orElse("text");
    }

    public boolean isFeatureAllowed(Long userId, String feature) {
        if (feature == null || feature.isBlank()) {
            return false;
        }
        return Arrays.stream(getUserAllowedFeatures(userId).split(","))
                .map(String::trim)
                .anyMatch(feature::equalsIgnoreCase);
    }

    public Integer getUserContextTurns(Long userId) {
        return jdbcTemplate.query("""
                SELECT mp.context_turns
                FROM user_order o
                JOIN membership_plan mp ON mp.is_deleted = 0 AND (
                    (o.package_type REGEXP '^[0-9]+$' AND mp.id = CAST(o.package_type AS UNSIGNED))
                    OR mp.plan_name = o.package_type)
                WHERE o.user_id = ? AND o.pay_status = 'PAID' AND o.is_deleted = 0
                  AND (o.expire_time IS NULL OR o.expire_time > NOW(3))
                ORDER BY o.expire_time IS NULL DESC, o.expire_time DESC, o.id DESC
                LIMIT 1
                """, (rs, rowNum) -> rs.getObject("context_turns", Integer.class), userId)
                .stream().findFirst().orElse(null);
    }

    @Transactional
    public void updateMembership(Long userId, boolean enabled, Long planId, String expireAtText) {
        OffsetDateTime now = OffsetDateTime.now();
        jdbcTemplate.update("""
                UPDATE user_order SET is_deleted = 1, update_time = ?
                WHERE user_id = ? AND pay_status = 'PAID' AND is_deleted = 0
                  AND (expire_time IS NULL OR expire_time > NOW(3))
                """, toTimestamp(now), userId);
        if (!enabled) {
            return;
        }
        MembershipPlan plan = findPlan(planId);
        OffsetDateTime expireAt = parseExpireAt(expireAtText);
        jdbcTemplate.update("""
                INSERT INTO user_order(user_id, package_type, amount, expire_time, remaining_quota,
                    pay_status, create_time, update_time, is_deleted)
                VALUES (?, ?, ?, ?, ?, 'PAID', ?, ?, 0)
                """, userId, plan.name(), plan.price(), toTimestamp(expireAt), plan.quotaTokens(),
                toTimestamp(now), toTimestamp(now));
    }

    public int getMemoryRecallLimit(Long userId) {
        Integer validityDays = jdbcTemplate.query("""
                SELECT mp.validity_days
                FROM user_order o
                JOIN membership_plan mp ON mp.is_deleted = 0 AND (
                    (o.package_type REGEXP '^[0-9]+$' AND mp.id = CAST(o.package_type AS UNSIGNED))
                    OR mp.plan_name = o.package_type)
                WHERE o.user_id = ? AND o.pay_status = 'PAID' AND o.is_deleted = 0
                  AND (o.expire_time IS NULL OR o.expire_time > NOW(3))
                ORDER BY o.expire_time IS NULL DESC, o.expire_time DESC, o.id DESC
                LIMIT 1
                """, (rs, rowNum) -> rs.getObject("validity_days", Integer.class), userId)
                .stream().findFirst().orElse(null);
        if (validityDays == null) {
            return intConfig("memoryRecallFreeTier", 5);
        }
        if (validityDays >= 365) {
            return intConfig("memoryRecallYearlyTier", 15);
        }
        return intConfig("memoryRecallMonthlyTier", 10);
    }

    private int intConfig(String key, int fallback) {
        return platformConfigService.findConfigValue("chat", key)
                .map(Integer::parseInt).orElse(fallback);
    }

    public int countActiveMembers() {
        Integer count = jdbcTemplate.queryForObject("""
                SELECT COUNT(DISTINCT user_id) FROM user_order
                WHERE pay_status = 'PAID' AND is_deleted = 0
                  AND (expire_time IS NULL OR expire_time > NOW(3))
                """, Integer.class);
        return count == null ? 0 : count;
    }

    public long findPlanQuotaTokens(Long planId) {
        if (planId == null) return 0;
        Long quota = jdbcTemplate.query(
                "SELECT quota_tokens FROM membership_plan WHERE id = ? AND is_deleted = 0 AND plan_type = 'MEMBER' LIMIT 1",
                (rs, rowNum) -> rs.getLong("quota_tokens"), planId)
                .stream().findFirst().orElse(0L);
        return quota;
    }

    private MembershipPlan findPlan(Long planId) {
        if (planId == null) {
            return new MembershipPlan("管理员会员", BigDecimal.ZERO, 0L);
        }
        return jdbcTemplate.query("""
                SELECT plan_name, price, quota_tokens FROM membership_plan
                WHERE id = ? AND is_deleted = 0 AND plan_type = 'MEMBER' LIMIT 1
                """, (rs, rowNum) -> new MembershipPlan(rs.getString("plan_name"),
                rs.getBigDecimal("price"), rs.getLong("quota_tokens")), planId)
                .stream().findFirst().orElseThrow(() -> new BusinessException(40471, "套餐未找到"));
    }

    private static OffsetDateTime parseExpireAt(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return OffsetDateTime.parse(value.trim());
        } catch (java.time.format.DateTimeParseException ignored) {
            return LocalDateTime.parse(value.trim(), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                    .atZone(ZoneId.systemDefault()).toOffsetDateTime();
        }
    }

    private static String cleanStatus(String value) {
        return value == null || value.isBlank() ? "会员" : value.trim();
    }

    private static Timestamp toTimestamp(OffsetDateTime value) {
        return value == null ? null : Timestamp.from(value.toInstant());
    }

    record MembershipInfo(String status, OffsetDateTime expireAt, Long planId) {
    }

    private record MembershipPlan(String name, BigDecimal price, Long quotaTokens) {
    }
}
