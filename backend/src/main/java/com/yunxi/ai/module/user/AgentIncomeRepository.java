package com.yunxi.ai.module.user;

import com.yunxi.ai.module.user.dto.AgentIncomeRecordResponse;
import com.yunxi.ai.module.user.dto.AgentRewardOrdersResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Repository
public class AgentIncomeRepository {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final JdbcTemplate jdbcTemplate;

    public AgentIncomeRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public BigDecimal totalIncome(Long agentUserId) {
        BigDecimal value = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(commission_amount), 0) FROM agent_commission_record WHERE agent_user_id = ?",
                BigDecimal.class,
                agentUserId
        );
        return value == null ? BigDecimal.ZERO : value;
    }

    public BigDecimal withdrawnIncome(Long agentUserId) {
        BigDecimal value = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(actual_amount), 0) FROM agent_withdrawal_order WHERE user_id = ? AND status = 'SUCCESS'",
                BigDecimal.class,
                agentUserId
        );
        return value == null ? BigDecimal.ZERO : value;
    }

    public List<AgentIncomeRecordResponse> records(Long agentUserId, String status, String timeRange) {
        QueryParts query = buildQuery(agentUserId, status, timeRange);
        query.sql += " ORDER BY c.created_at DESC, c.id DESC LIMIT 100";
        String platformRewardTitle = platformRewardTitle();
        return jdbcTemplate.query(query.sql, (rs, rowNum) -> mapRecord(rs, platformRewardTitle), query.args.toArray());
    }

    public AgentRewardOrdersResponse rewardOrders(Long agentUserId, String status, String timeRange) {
        QueryParts baseQuery = buildQuery(agentUserId, status, timeRange);
        baseQuery.sql += " AND c.package_id = 0";
        AgentRewardOrdersResponse response = new AgentRewardOrdersResponse();
        response.setTotalOrders(queryInteger("SELECT COUNT(*) FROM (" + baseQuery.sql + ") t", baseQuery.args));
        response.setTotalOrderAmount(queryBigDecimal("SELECT COALESCE(SUM(t.order_amount), 0) FROM (" + baseQuery.sql + ") t", baseQuery.args));
        response.setTotalRewardAmount(queryBigDecimal("SELECT COALESCE(SUM(t.commission_amount), 0) FROM (" + baseQuery.sql + ") t", baseQuery.args));

        QueryParts recordQuery = buildQuery(agentUserId, status, timeRange);
        recordQuery.sql += " AND c.package_id = 0";
        recordQuery.sql += " ORDER BY c.created_at DESC, c.id DESC LIMIT 100";
        String platformRewardTitle = platformRewardTitle();
        response.setRecords(jdbcTemplate.query(recordQuery.sql, (rs, rowNum) -> mapRecord(rs, platformRewardTitle), recordQuery.args.toArray()));
        return response;
    }

    private Integer queryInteger(String sql, List<Object> args) {
        Integer value = jdbcTemplate.queryForObject(sql, Integer.class, args.toArray());
        return value == null ? 0 : value;
    }

    private BigDecimal queryBigDecimal(String sql, List<Object> args) {
        BigDecimal value = jdbcTemplate.queryForObject(sql, BigDecimal.class, args.toArray());
        return value == null ? BigDecimal.ZERO : value;
    }

    private QueryParts buildQuery(Long agentUserId, String status, String timeRange) {
        QueryParts query = new QueryParts();
        query.sql = "SELECT c.id, c.order_no, c.buyer_user_id, c.package_id, c.package_name, c.order_amount, " +
                "c.commission_rate, c.commission_amount, c.status, c.created_at, " +
                "u.mobile, u.email, u.username " +
                "FROM agent_commission_record c " +
                "LEFT JOIN sys_user u ON c.buyer_user_id = u.id WHERE c.agent_user_id = ?";
        query.args.add(agentUserId);

        String normalizedStatus = normalizeStatus(status);
        if (StringUtils.hasText(normalizedStatus)) {
            query.sql += " AND c.status = ?";
            query.args.add(normalizedStatus);
        }

        String normalizedTimeRange = normalizeTimeRange(timeRange);
        if ("CURRENT".equals(normalizedTimeRange)) {
            query.sql += " AND c.created_at >= DATE_FORMAT(CURDATE(), '%Y-%m-01')";
        } else if ("LAST".equals(normalizedTimeRange)) {
            query.sql += " AND c.created_at >= DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), '%Y-%m-01') " +
                    "AND c.created_at < DATE_FORMAT(CURDATE(), '%Y-%m-01')";
        } else if ("THREE_MONTHS".equals(normalizedTimeRange)) {
            query.sql += " AND c.created_at >= DATE_SUB(CURDATE(), INTERVAL 3 MONTH)";
        }
        return query;
    }

    private AgentIncomeRecordResponse mapRecord(ResultSet rs, String platformRewardTitle) throws java.sql.SQLException {
        AgentIncomeRecordResponse item = new AgentIncomeRecordResponse();
        item.setId(rs.getLong("id"));
        item.setOrderNo(rs.getString("order_no"));
        item.setBuyerUserId(rs.getLong("buyer_user_id"));
        item.setBuyerAccount(maskAccount(firstText(rs.getString("mobile"), rs.getString("email"), rs.getString("username"))));
        String packageName = rs.getString("package_name");
        boolean platformReward = rs.getLong("package_id") == 0;
        item.setPackageName(platformReward ? rewardDisplayName(packageName, platformRewardTitle) : packageName);
        item.setPlatformReward(platformReward ? 1 : 0);
        item.setRemark(platformReward ? rewardRemark(packageName) : null);
        item.setOrderAmount(rs.getBigDecimal("order_amount"));
        item.setCommissionRate(rs.getBigDecimal("commission_rate"));
        item.setCommissionAmount(rs.getBigDecimal("commission_amount"));
        item.setStatus(rs.getString("status"));
        Timestamp createdAt = rs.getTimestamp("created_at");
        item.setCreatedAt(createdAt == null ? null : createdAt.toLocalDateTime().format(DATE_TIME_FORMATTER));
        return item;
    }

    private String platformRewardTitle() {
        List<String> values = jdbcTemplate.query(
                "SELECT config_value FROM app_config WHERE config_key = 'agent_platform_reward_title' LIMIT 1",
                (rs, rowNum) -> rs.getString("config_value")
        );
        return values.isEmpty() ? "" : values.get(0);
    }

    private String rewardDisplayName(String packageName, String fallbackTitle) {
        if (StringUtils.hasText(packageName) && (packageName.startsWith("后台奖励|") || packageName.startsWith("自动奖励|"))) {
            String[] parts = packageName.split("\\|", -1);
            if (parts.length > 1 && StringUtils.hasText(parts[1])) {
                return parts[1].trim();
            }
        }
        return firstText(fallbackTitle, "平台发放奖励");
    }

    private String rewardRemark(String packageName) {
        if (!StringUtils.hasText(packageName)) {
            return "";
        }
        String remark = packageName.trim();
        if (remark.startsWith("后台奖励|") || remark.startsWith("自动奖励|")) {
            String[] parts = remark.split("\\|", -1);
            return parts.length > 2 ? parts[2].trim() : "";
        }
        if (remark.startsWith("后台奖励-")) {
            remark = remark.substring("后台奖励-".length()).trim();
        } else if (remark.startsWith("自动奖励-")) {
            remark = remark.substring("自动奖励-".length()).trim();
        }
        return remark;
    }

    private String firstText(String... values) {
        for (String value : values) {
            if (StringUtils.hasText(value)) {
                return value.trim();
            }
        }
        return "未知用户";
    }

    private String maskAccount(String value) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        String trimmed = value.trim();
        if (trimmed.contains("@")) {
            String[] parts = trimmed.split("@", 2);
            String prefix = parts[0];
            String maskedPrefix = prefix.length() <= 3 ? prefix + "***" : prefix.substring(0, 3) + "***";
            return maskedPrefix + "@" + parts[1];
        }
        if (trimmed.matches("^1[3-9]\\d{9}$")) {
            return trimmed.substring(0, 3) + "****" + trimmed.substring(7);
        }
        if (trimmed.length() <= 4) {
            return trimmed;
        }
        return trimmed.substring(0, 2) + "***" + trimmed.substring(trimmed.length() - 2);
    }

    private String normalizeStatus(String status) {
        if (!StringUtils.hasText(status) || "ALL".equalsIgnoreCase(status.trim())) {
            return "";
        }
        String value = status.trim().toUpperCase(Locale.ROOT);
        if ("SETTLED".equals(value) || "PENDING".equals(value)) {
            return value;
        }
        return "";
    }

    private String normalizeTimeRange(String timeRange) {
        if (!StringUtils.hasText(timeRange)) {
            return "ALL";
        }
        String value = timeRange.trim().toUpperCase(Locale.ROOT);
        if ("CURRENT".equals(value) || "LAST".equals(value) || "THREE_MONTHS".equals(value)) {
            return value;
        }
        return "ALL";
    }

    private static class QueryParts {
        private String sql;
        private final List<Object> args = new ArrayList<Object>();
    }
}
