package com.yunxi.ai.module.payment;

import com.yunxi.ai.module.member.MemberPackageResponse;
import com.yunxi.ai.module.payment.dto.PaymentOrderStatusResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.sql.Timestamp;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class PaymentOrderRepository {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private final JdbcTemplate jdbcTemplate;

    public PaymentOrderRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void createPendingOrder(String orderNo, Long userId, MemberPackageResponse memberPackage, String payMethod) {
        jdbcTemplate.update(
                "INSERT INTO member_order (order_no, user_id, package_id, package_type, package_name, pay_method, amount, status) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, 'PENDING')",
                orderNo,
                userId,
                memberPackage.getId(),
                memberPackage.getPackageType(),
                memberPackage.getName(),
                payMethod,
                memberPackage.getPrice()
        );
    }

    public void updatePayUrl(String orderNo, String payUrl) {
        jdbcTemplate.update(
                "UPDATE member_order SET pay_url = ?, updated_at = NOW() WHERE order_no = ?",
                payUrl,
                orderNo
        );
    }

    public Optional<PaymentOrderStatusResponse> findStatusByOrderNo(Long userId, String orderNo) {
        List<PaymentOrderStatusResponse> orders = jdbcTemplate.query(
                "SELECT order_no, package_name, package_type, pay_method, amount, status, paid_at FROM member_order " +
                        "WHERE user_id = ? AND order_no = ? LIMIT 1",
                (rs, rowNum) -> {
                    PaymentOrderStatusResponse item = new PaymentOrderStatusResponse();
                    item.setOrderNo(rs.getString("order_no"));
                    item.setPackageName(rs.getString("package_name"));
                    item.setPackageType(rs.getString("package_type"));
                    item.setPayMethod(rs.getString("pay_method"));
                    item.setAmount(rs.getBigDecimal("amount"));
                    item.setStatus(rs.getString("status"));
                    Timestamp paidAt = rs.getTimestamp("paid_at");
                    if (paidAt != null) {
                        item.setPaidAt(paidAt.toLocalDateTime().format(DATE_TIME_FORMATTER));
                    }
                    return item;
                },
                userId,
                orderNo
        );
        return orders.isEmpty() ? Optional.empty() : Optional.of(orders.get(0));
    }

    public Optional<PaymentOrder> findByOrderNo(String orderNo) {
        List<PaymentOrder> orders = jdbcTemplate.query(
                "SELECT id, order_no, user_id, package_id, package_type, package_name, pay_method, amount, status, pay_url, third_trade_no, paid_at " +
                        "FROM member_order WHERE order_no = ? LIMIT 1",
                (rs, rowNum) -> {
                    PaymentOrder item = new PaymentOrder();
                    item.setId(rs.getLong("id"));
                    item.setOrderNo(rs.getString("order_no"));
                    item.setUserId(rs.getLong("user_id"));
                    item.setPackageId(rs.getLong("package_id"));
                    item.setPackageType(rs.getString("package_type"));
                    item.setPackageName(rs.getString("package_name"));
                    item.setPayMethod(rs.getString("pay_method"));
                    item.setAmount(rs.getBigDecimal("amount"));
                    item.setStatus(rs.getString("status"));
                    item.setPayUrl(rs.getString("pay_url"));
                    Timestamp paidAt = rs.getTimestamp("paid_at");
                    if (paidAt != null) {
                        item.setPaidAt(paidAt.toLocalDateTime().format(DATE_TIME_FORMATTER));
                    }
                    return item;
                },
                orderNo
        );
        return orders.isEmpty() ? Optional.empty() : Optional.of(orders.get(0));
    }

    public int markPaidIfPending(String orderNo, String thirdTradeNo) {
        return jdbcTemplate.update(
                "UPDATE member_order SET status = 'PAID', third_trade_no = ?, paid_at = NOW(), updated_at = NOW() " +
                        "WHERE order_no = ? AND status = 'PENDING'",
                thirdTradeNo,
                orderNo
        );
    }

    public boolean hasBenefitsGranted(String orderNo) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM member_order WHERE order_no = ? AND benefits_granted_at IS NOT NULL",
                Integer.class,
                orderNo
        );
        return count != null && count > 0;
    }

    public void markBenefitsGranted(String orderNo) {
        jdbcTemplate.update(
                "UPDATE member_order SET benefits_granted_at = COALESCE(benefits_granted_at, NOW()), updated_at = NOW() WHERE order_no = ?",
                orderNo
        );
    }

    public boolean userHasOrderBenefits(PaymentOrder order, Integer validDays, Integer giftMemberDays) {
        if (order == null || order.getUserId() == null || order.getPackageId() == null) {
            return false;
        }
        String memberLevel = "PACKAGE_" + order.getPackageId();
        if ("AGENT".equalsIgnoreCase(order.getPackageType())) {
            return userHasAgentOrderBenefits(order, memberLevel, validDays, giftMemberDays);
        }
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_user WHERE id = ? AND member_level = ? AND " +
                        "((? <= 0 AND member_expire_time IS NULL) OR (? > 0 AND member_expire_time IS NOT NULL))",
                Integer.class,
                order.getUserId(),
                memberLevel,
                validDays == null ? 0 : validDays,
                validDays == null ? 0 : validDays
        );
        return count != null && count > 0;
    }

    public void grantPackageBenefits(PaymentOrder order, Integer validDays, Integer giftMemberDays) {
        String memberLevel = "PACKAGE_" + order.getPackageId();
        if ("AGENT".equalsIgnoreCase(order.getPackageType())) {
            grantAgentBenefits(order, memberLevel, validDays, giftMemberDays);
            return;
        }
        if (validDays == null || validDays <= 0) {
            jdbcTemplate.update(
                    "UPDATE sys_user SET member_level = ?, member_expire_time = NULL, updated_at = NOW() WHERE id = ?",
                    memberLevel,
                    order.getUserId()
            );
            return;
        }
        jdbcTemplate.update(
                "UPDATE sys_user SET member_level = ?, member_expire_time = DATE_ADD(NOW(), INTERVAL ? DAY), updated_at = NOW() WHERE id = ?",
                memberLevel,
                validDays,
                order.getUserId()
        );
    }

    public void grantAgentCommission(PaymentOrder order) {
        if (order == null || order.getAmount() == null) {
            return;
        }
        if (!"MEMBER".equalsIgnoreCase(order.getPackageType()) && !"AGENT".equalsIgnoreCase(order.getPackageType())) {
            return;
        }
        List<AgentCommissionTarget> targets = jdbcTemplate.query(
                "SELECT agent.id AS agent_user_id, COALESCE(pkg.commission_rate, 0) AS commission_rate " +
                        "FROM sys_user buyer " +
                        "JOIN sys_user agent ON buyer.inviter_user_id = agent.id " +
                        "LEFT JOIN member_package pkg ON agent.agent_level = pkg.name AND pkg.package_type = 'AGENT' " +
                        "WHERE buyer.id = ? AND agent.agent_level IS NOT NULL AND agent.agent_level <> '' " +
                        "AND (agent.agent_expire_time IS NULL OR agent.agent_expire_time > NOW()) LIMIT 1",
                (rs, rowNum) -> new AgentCommissionTarget(rs.getLong("agent_user_id"), rs.getBigDecimal("commission_rate")),
                order.getUserId()
        );
        if (targets.isEmpty()) {
            return;
        }
        AgentCommissionTarget target = targets.get(0);
        BigDecimal rate = target.commissionRate == null ? BigDecimal.ZERO : target.commissionRate;
        if (rate.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        BigDecimal amount = order.getAmount()
                .multiply(rate)
                .divide(new BigDecimal("100"), 2, BigDecimal.ROUND_HALF_UP);
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        jdbcTemplate.update(
                "INSERT IGNORE INTO agent_commission_record " +
                        "(agent_user_id, buyer_user_id, order_no, package_id, package_name, order_amount, commission_rate, commission_amount, status) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'SETTLED')",
                target.agentUserId,
                order.getUserId(),
                order.getOrderNo(),
                order.getPackageId(),
                order.getPackageName(),
                order.getAmount(),
                rate,
                amount
        );
        grantAutoAgentRewardIfMatched(target.agentUserId);
    }

    private void grantAutoAgentRewardIfMatched(Long agentUserId) {
        if (agentUserId == null) {
            return;
        }
        List<AutoAgentRewardRule> rules = autoAgentRewardRules();
        if (rules.isEmpty()) {
            return;
        }
        int customers = countInvitedCustomers(agentUserId);
        BigDecimal developerIncome = developerIncome(agentUserId);
        for (AutoAgentRewardRule rule : rules) {
            if (rule.enabled != 1 || rule.rewardAmount.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            if (rule.customerThreshold <= 0 && rule.developerIncomeThreshold.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            boolean matchedByCustomer = rule.customerThreshold > 0 && customers >= rule.customerThreshold;
            boolean matchedByIncome = rule.developerIncomeThreshold.compareTo(BigDecimal.ZERO) > 0 && developerIncome.compareTo(rule.developerIncomeThreshold) >= 0;
            if (!matchedByCustomer && !matchedByIncome) {
                continue;
            }
            jdbcTemplate.update(
                    "INSERT IGNORE INTO agent_commission_record " +
                            "(agent_user_id, buyer_user_id, order_no, package_id, package_name, order_amount, commission_rate, commission_amount, status) " +
                            "VALUES (?, ?, ?, 0, ?, ?, 100, ?, 'SETTLED')",
                    agentUserId,
                    agentUserId,
                    autoRewardOrderNo(rule.id, agentUserId),
                    rewardPackageName("自动奖励", rule.displayName, rule.remark),
                    rule.rewardAmount,
                    rule.rewardAmount
            );
        }
    }

    private List<AutoAgentRewardRule> autoAgentRewardRules() {
        String json = config("agent_auto_reward_rules", "");
        if (StringUtils.hasText(json)) {
            try {
                List<AutoAgentRewardRule> rules = OBJECT_MAPPER.readValue(json, new TypeReference<List<AutoAgentRewardRule>>() {});
                if (rules != null) {
                    return normalizeAutoAgentRewardRules(rules);
                }
            } catch (Exception ignored) {
                // Fall back to the legacy single-rule config when stored JSON is invalid.
            }
        }
        List<AutoAgentRewardRule> rules = new ArrayList<AutoAgentRewardRule>();
        AutoAgentRewardRule rule = new AutoAgentRewardRule();
        rule.id = "DEFAULT";
        rule.enabled = intConfig("agent_auto_reward_enabled", 0);
        rule.customerThreshold = intConfig("agent_auto_reward_customer_threshold", 0);
        rule.developerIncomeThreshold = decimalConfig("agent_auto_reward_developer_income_threshold", BigDecimal.ZERO);
        rule.rewardAmount = decimalConfig("agent_auto_reward_amount", BigDecimal.ZERO);
        rule.displayName = config("agent_platform_reward_title", "平台发放奖励");
        rule.remark = config("agent_auto_reward_remark", "");
        rules.add(rule);
        return normalizeAutoAgentRewardRules(rules);
    }

    private List<AutoAgentRewardRule> normalizeAutoAgentRewardRules(List<AutoAgentRewardRule> source) {
        List<AutoAgentRewardRule> rules = new ArrayList<AutoAgentRewardRule>();
        for (AutoAgentRewardRule rule : source) {
            if (rule == null) {
                continue;
            }
            if (!StringUtils.hasText(rule.id)) {
                continue;
            }
            rule.id = rule.id.trim().replaceAll("[^A-Za-z0-9_]", "");
            rule.enabled = rule.enabled == 1 ? 1 : 0;
            rule.customerThreshold = Math.max(rule.customerThreshold, 0);
            rule.developerIncomeThreshold = rule.developerIncomeThreshold == null ? BigDecimal.ZERO : rule.developerIncomeThreshold.setScale(2, BigDecimal.ROUND_HALF_UP);
            rule.rewardAmount = rule.rewardAmount == null ? BigDecimal.ZERO : rule.rewardAmount.setScale(2, BigDecimal.ROUND_HALF_UP);
            rule.displayName = StringUtils.hasText(rule.displayName) ? rule.displayName.trim() : "平台发放奖励";
            rule.remark = StringUtils.hasText(rule.remark) ? rule.remark.trim() : "";
            rules.add(rule);
        }
        return rules;
    }

    private String autoRewardOrderNo(String ruleId, Long agentUserId) {
        if ("DEFAULT".equals(ruleId)) {
            return "AUTO_AGENT_REWARD_" + agentUserId;
        }
        return "AUTO_AGENT_REWARD_" + ruleId + "_" + agentUserId;
    }

    private String rewardPackageName(String source, String displayName, String remark) {
        return source + "|" + packageText(displayName) + "|" + packageText(remark);
    }

    private String packageText(String value) {
        return StringUtils.hasText(value) ? value.trim().replace("|", "｜") : "";
    }

    private int countInvitedCustomers(Long agentUserId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_user WHERE inviter_user_id = ?",
                Integer.class,
                agentUserId
        );
        return count == null ? 0 : count;
    }

    private BigDecimal developerIncome(Long agentUserId) {
        BigDecimal value = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(order_amount - commission_amount), 0) FROM agent_commission_record WHERE agent_user_id = ?",
                BigDecimal.class,
                agentUserId
        );
        return value == null ? BigDecimal.ZERO : value;
    }

    private String config(String key, String defaultValue) {
        List<String> values = jdbcTemplate.query(
                "SELECT config_value FROM app_config WHERE config_key = ? LIMIT 1",
                (rs, rowNum) -> rs.getString("config_value"),
                key
        );
        if (values.isEmpty() || !org.springframework.util.StringUtils.hasText(values.get(0))) {
            return defaultValue;
        }
        return values.get(0);
    }

    private int intConfig(String key, int defaultValue) {
        try {
            return Integer.parseInt(config(key, String.valueOf(defaultValue)).trim());
        } catch (Exception ex) {
            return defaultValue;
        }
    }

    private BigDecimal decimalConfig(String key, BigDecimal defaultValue) {
        try {
            return new BigDecimal(config(key, defaultValue.toPlainString()).trim());
        } catch (Exception ex) {
            return defaultValue;
        }
    }

    private void grantAgentBenefits(PaymentOrder order, String memberLevel, Integer agentValidDays, Integer giftMemberDays) {
        if (agentValidDays == null || agentValidDays <= 0) {
            if (giftMemberDays == null || giftMemberDays <= 0) {
                jdbcTemplate.update(
                        "UPDATE sys_user SET member_level = ?, member_expire_time = NULL, agent_level = ?, agent_expire_time = NULL, updated_at = NOW() WHERE id = ?",
                        memberLevel,
                        order.getPackageName(),
                        order.getUserId()
                );
                return;
            }
            jdbcTemplate.update(
                    "UPDATE sys_user SET member_level = ?, member_expire_time = DATE_ADD(NOW(), INTERVAL ? DAY), agent_level = ?, agent_expire_time = NULL, updated_at = NOW() WHERE id = ?",
                    memberLevel,
                    giftMemberDays,
                    order.getPackageName(),
                    order.getUserId()
            );
            return;
        }
        if (giftMemberDays == null || giftMemberDays <= 0) {
            jdbcTemplate.update(
                    "UPDATE sys_user SET member_level = ?, member_expire_time = NULL, agent_level = ?, agent_expire_time = DATE_ADD(NOW(), INTERVAL ? DAY), updated_at = NOW() WHERE id = ?",
                    memberLevel,
                    order.getPackageName(),
                    agentValidDays,
                    order.getUserId()
            );
            return;
        }
        jdbcTemplate.update(
                "UPDATE sys_user SET member_level = ?, member_expire_time = DATE_ADD(NOW(), INTERVAL ? DAY), " +
                        "agent_level = ?, agent_expire_time = DATE_ADD(NOW(), INTERVAL ? DAY), updated_at = NOW() WHERE id = ?",
                memberLevel,
                giftMemberDays,
                order.getPackageName(),
                agentValidDays,
                order.getUserId()
        );
    }

    private boolean userHasAgentOrderBenefits(PaymentOrder order, String memberLevel, Integer agentValidDays, Integer giftMemberDays) {
        int agentDays = agentValidDays == null ? 0 : agentValidDays;
        int memberDays = giftMemberDays == null ? 0 : giftMemberDays;
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_user WHERE id = ? AND member_level = ? AND agent_level = ? AND " +
                        "((? <= 0 AND agent_expire_time IS NULL) OR (? > 0 AND agent_expire_time IS NOT NULL)) AND " +
                        "((? <= 0 AND member_expire_time IS NULL) OR (? > 0 AND member_expire_time IS NOT NULL))",
                Integer.class,
                order.getUserId(),
                memberLevel,
                order.getPackageName(),
                agentDays,
                agentDays,
                memberDays,
                memberDays
        );
        return count != null && count > 0;
    }

    private static class AgentCommissionTarget {
        private final Long agentUserId;
        private final BigDecimal commissionRate;

        private AgentCommissionTarget(Long agentUserId, BigDecimal commissionRate) {
            this.agentUserId = agentUserId;
            this.commissionRate = commissionRate;
        }
    }

    private static class AutoAgentRewardRule {
        public String id;
        public int enabled;
        public int customerThreshold;
        public BigDecimal developerIncomeThreshold;
        public BigDecimal rewardAmount;
        public String displayName;
        public String remark;
    }
}
