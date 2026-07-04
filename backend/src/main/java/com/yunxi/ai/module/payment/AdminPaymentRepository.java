package com.yunxi.ai.module.payment;

import com.yunxi.ai.module.generation.dto.PageResponse;
import com.yunxi.ai.module.payment.dto.AdminPaymentConfigResponse;
import com.yunxi.ai.module.payment.dto.AdminPaymentOrderResponse;
import com.yunxi.ai.module.payment.dto.AdminPaymentReportResponse;
import com.yunxi.ai.module.payment.dto.AdminWithdrawalResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

@Repository
public class AdminPaymentRepository {

    private static final String WECHAT_H5_ENABLED_KEY = "payment_wechat_h5_enabled";
    private static final String WECHAT_APP_ID_KEY = "payment_wechat_app_id";
    private static final String WECHAT_MCH_ID_KEY = "payment_wechat_mch_id";
    private static final String WECHAT_NOTIFY_URL_KEY = "payment_wechat_notify_url";
    private static final String WECHAT_PRIVATE_KEY_PATH_KEY = "payment_wechat_private_key_path";
    private static final String WECHAT_API_V3_KEY_KEY = "payment_wechat_api_v3_key";
    private static final String ALIPAY_H5_ENABLED_KEY = "payment_alipay_h5_enabled";
    private static final String ALIPAY_APP_ID_KEY = "payment_alipay_app_id";
    private static final String ALIPAY_GATEWAY_URL_KEY = "payment_alipay_gateway_url";
    private static final String ALIPAY_NOTIFY_URL_KEY = "payment_alipay_notify_url";
    private static final String ALIPAY_PRIVATE_KEY_KEY = "payment_alipay_private_key";
    private static final String ALIPAY_PUBLIC_KEY_KEY = "payment_alipay_public_key";

    private final JdbcTemplate jdbcTemplate;

    public AdminPaymentRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public AdminPaymentConfigResponse paymentConfig() {
        AdminPaymentConfigResponse response = new AdminPaymentConfigResponse();
        response.setWechatH5Enabled(booleanConfig(WECHAT_H5_ENABLED_KEY, "WECHAT_H5_ENABLED", false));
        response.setWechatAppId(configOrEnv(WECHAT_APP_ID_KEY, "WECHAT_APP_ID"));
        response.setWechatMchId(configOrEnv(WECHAT_MCH_ID_KEY, "WECHAT_MCH_ID"));
        response.setWechatNotifyUrl(configOrEnv(WECHAT_NOTIFY_URL_KEY, "WECHAT_NOTIFY_URL"));
        response.setWechatPrivateKeyPath(configOrEnv(WECHAT_PRIVATE_KEY_PATH_KEY, "WECHAT_PRIVATE_KEY_PATH"));
        response.setWechatApiV3Key(maskSecret(configOrEnv(WECHAT_API_V3_KEY_KEY, "WECHAT_API_V3_KEY")));
        response.setAlipayH5Enabled(booleanConfig(ALIPAY_H5_ENABLED_KEY, "ALIPAY_H5_ENABLED", false));
        response.setAlipayAppId(configOrEnv(ALIPAY_APP_ID_KEY, "ALIPAY_APP_ID"));
        response.setAlipayGatewayUrl(stringOrDefault(configOrEnv(ALIPAY_GATEWAY_URL_KEY, "ALIPAY_GATEWAY_URL"), "https://openapi.alipay.com/gateway.do"));
        response.setAlipayNotifyUrl(configOrEnv(ALIPAY_NOTIFY_URL_KEY, "ALIPAY_NOTIFY_URL"));
        response.setAlipayPrivateKey(maskSecret(configOrEnv(ALIPAY_PRIVATE_KEY_KEY, "ALIPAY_PRIVATE_KEY")));
        response.setAlipayPublicKey(maskSecret(configOrEnv(ALIPAY_PUBLIC_KEY_KEY, "ALIPAY_PUBLIC_KEY")));
        return response;
    }

    public void savePaymentConfig(AdminPaymentConfigResponse request) {
        saveConfig(WECHAT_H5_ENABLED_KEY, enabledValue(request.getWechatH5Enabled()));
        saveConfig(WECHAT_APP_ID_KEY, request.getWechatAppId());
        saveConfig(WECHAT_MCH_ID_KEY, request.getWechatMchId());
        saveConfig(WECHAT_NOTIFY_URL_KEY, request.getWechatNotifyUrl());
        saveConfig(WECHAT_PRIVATE_KEY_PATH_KEY, request.getWechatPrivateKeyPath());
        saveSecretConfig(WECHAT_API_V3_KEY_KEY, request.getWechatApiV3Key());
        saveConfig(ALIPAY_H5_ENABLED_KEY, enabledValue(request.getAlipayH5Enabled()));
        saveConfig(ALIPAY_APP_ID_KEY, request.getAlipayAppId());
        saveConfig(ALIPAY_GATEWAY_URL_KEY, request.getAlipayGatewayUrl());
        saveConfig(ALIPAY_NOTIFY_URL_KEY, request.getAlipayNotifyUrl());
        saveSecretConfig(ALIPAY_PRIVATE_KEY_KEY, request.getAlipayPrivateKey());
        saveSecretConfig(ALIPAY_PUBLIC_KEY_KEY, request.getAlipayPublicKey());
    }

    public PageResponse<AdminPaymentOrderResponse> orderPage(int page, int pageSize, String keyword, String status, String payMethod, boolean refundOnly) {
        int safePage = Math.max(page, 1);
        int safePageSize = Math.min(Math.max(pageSize, 1), 100);
        QueryParts query = orderQuery(keyword, status, payMethod, refundOnly, false);
        query.sql += " ORDER BY o.created_at DESC, o.id DESC LIMIT ? OFFSET ?";
        query.args.add(safePageSize);
        query.args.add((safePage - 1) * safePageSize);
        List<AdminPaymentOrderResponse> records = jdbcTemplate.query(query.sql, (rs, rowNum) -> mapOrder(rs), query.args.toArray());
        return new PageResponse<AdminPaymentOrderResponse>(safePage, safePageSize, countOrders(keyword, status, payMethod, refundOnly), records);
    }

    public AdminPaymentReportResponse report() {
        AdminPaymentReportResponse response = new AdminPaymentReportResponse();
        response.setTotalOrders(count("SELECT COUNT(*) FROM member_order"));
        response.setPendingOrders(count("SELECT COUNT(*) FROM member_order WHERE status = 'PENDING'"));
        response.setPaidOrders(count("SELECT COUNT(*) FROM member_order WHERE status = 'PAID'"));
        response.setRefundOrders(count("SELECT COUNT(*) FROM member_order WHERE status IN ('REFUNDING', 'REFUNDED', 'REFUND_FAILED')"));
        response.setTotalAmount(sum("SELECT COALESCE(SUM(amount), 0) FROM member_order WHERE status = 'PAID'"));
        response.setTodayAmount(sum("SELECT COALESCE(SUM(amount), 0) FROM member_order WHERE status = 'PAID' AND paid_at >= CURDATE() AND paid_at < DATE_ADD(CURDATE(), INTERVAL 1 DAY)"));
        response.setWechatAmount(sum("SELECT COALESCE(SUM(amount), 0) FROM member_order WHERE status = 'PAID' AND pay_method = 'WECHAT'"));
        response.setAlipayAmount(sum("SELECT COALESCE(SUM(amount), 0) FROM member_order WHERE status = 'PAID' AND pay_method = 'ALIPAY'"));
        return response;
    }

    public void deleteOrder(Long id) {
        jdbcTemplate.update("DELETE FROM member_order WHERE id = ?", id);
    }

    public void deleteOrders(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        jdbcTemplate.batchUpdate(
                "DELETE FROM member_order WHERE id = ?",
                ids,
                Math.min(ids.size(), 100),
                (ps, id) -> ps.setLong(1, id)
        );
    }

    public PageResponse<AdminWithdrawalResponse> withdrawalPage(int page, int pageSize, String keyword, String status) {
        int safePage = Math.max(page, 1);
        int safePageSize = Math.min(Math.max(pageSize, 1), 100);
        QueryParts query = withdrawalQuery(keyword, status, false);
        query.sql += " ORDER BY w.created_at DESC, w.id DESC LIMIT ? OFFSET ?";
        query.args.add(safePageSize);
        query.args.add((safePage - 1) * safePageSize);
        List<AdminWithdrawalResponse> records = jdbcTemplate.query(query.sql, (rs, rowNum) -> mapWithdrawal(rs), query.args.toArray());
        QueryParts countQuery = withdrawalQuery(keyword, status, true);
        return new PageResponse<AdminWithdrawalResponse>(safePage, safePageSize, count(countQuery.sql, countQuery.args), records);
    }

    public void updateWithdrawalStatus(Long id, String status) {
        jdbcTemplate.update("UPDATE agent_withdrawal_order SET status = ?, updated_at = NOW() WHERE id = ?", status, id);
    }

    public void updateWithdrawalStatuses(List<Long> ids, String status) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        jdbcTemplate.batchUpdate(
                "UPDATE agent_withdrawal_order SET status = ?, updated_at = NOW() WHERE id = ?",
                ids,
                Math.min(ids.size(), 100),
                (ps, id) -> {
                    ps.setString(1, status);
                    ps.setLong(2, id);
                }
        );
    }

    public void deleteWithdrawal(Long id) {
        jdbcTemplate.update("DELETE FROM agent_withdrawal_order WHERE id = ?", id);
    }

    public void deleteWithdrawals(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        jdbcTemplate.batchUpdate(
                "DELETE FROM agent_withdrawal_order WHERE id = ?",
                ids,
                Math.min(ids.size(), 100),
                (ps, id) -> ps.setLong(1, id)
        );
    }

    public List<AdminWithdrawalResponse> exportPendingPaymentWithdrawals() {
        QueryParts query = withdrawalQuery(null, "PENDING_PAYMENT", false);
        query.sql += " ORDER BY w.created_at ASC, w.id ASC";
        return jdbcTemplate.query(query.sql, (rs, rowNum) -> mapWithdrawal(rs), query.args.toArray());
    }

    private long countOrders(String keyword, String status, String payMethod, boolean refundOnly) {
        QueryParts query = orderQuery(keyword, status, payMethod, refundOnly, true);
        return count(query.sql, query.args);
    }

    private QueryParts orderQuery(String keyword, String status, String payMethod, boolean refundOnly, boolean count) {
        QueryParts query = new QueryParts();
        query.sql = count
                ? "SELECT COUNT(*) FROM member_order o LEFT JOIN sys_user u ON o.user_id = u.id WHERE 1 = 1"
                : "SELECT o.id, o.order_no, o.user_id, u.username, o.package_type, o.package_name, o.pay_method, o.amount, o.status, " +
                "o.third_trade_no, o.pay_url, o.paid_at, o.created_at, o.updated_at FROM member_order o " +
                "LEFT JOIN sys_user u ON o.user_id = u.id WHERE 1 = 1";
        if (StringUtils.hasText(keyword)) {
            query.sql += " AND (o.order_no LIKE ? OR u.username LIKE ? OR o.package_name LIKE ?)";
            String like = "%" + keyword.trim() + "%";
            query.args.add(like);
            query.args.add(like);
            query.args.add(like);
        }
        if (StringUtils.hasText(status)) {
            query.sql += " AND o.status = ?";
            query.args.add(status.trim().toUpperCase(java.util.Locale.ROOT));
        }
        if (StringUtils.hasText(payMethod)) {
            query.sql += " AND o.pay_method = ?";
            query.args.add(payMethod.trim().toUpperCase(java.util.Locale.ROOT));
        }
        if (refundOnly) {
            query.sql += " AND o.status IN ('REFUNDING', 'REFUNDED', 'REFUND_FAILED')";
        }
        return query;
    }

    private QueryParts withdrawalQuery(String keyword, String status, boolean count) {
        QueryParts query = new QueryParts();
        query.sql = count
                ? "SELECT COUNT(*) FROM agent_withdrawal_order w LEFT JOIN sys_user u ON w.user_id = u.id WHERE 1 = 1"
                : "SELECT w.id, w.order_no, w.user_id, u.username, w.real_name, w.account, w.amount, w.actual_amount, w.status, w.created_at, w.updated_at " +
                "FROM agent_withdrawal_order w LEFT JOIN sys_user u ON w.user_id = u.id WHERE 1 = 1";
        if (StringUtils.hasText(keyword)) {
            query.sql += " AND (w.order_no LIKE ? OR u.username LIKE ? OR w.real_name LIKE ? OR w.account LIKE ?)";
            String like = "%" + keyword.trim() + "%";
            query.args.add(like);
            query.args.add(like);
            query.args.add(like);
            query.args.add(like);
        }
        if (StringUtils.hasText(status)) {
            query.sql += " AND w.status = ?";
            query.args.add(status.trim().toUpperCase(java.util.Locale.ROOT));
        }
        return query;
    }

    private AdminPaymentOrderResponse mapOrder(ResultSet rs) throws java.sql.SQLException {
        AdminPaymentOrderResponse item = new AdminPaymentOrderResponse();
        item.setId(rs.getLong("id"));
        item.setOrderNo(rs.getString("order_no"));
        item.setUserId(rs.getLong("user_id"));
        item.setUsername(rs.getString("username"));
        item.setPackageType(rs.getString("package_type"));
        item.setPackageName(rs.getString("package_name"));
        item.setPayMethod(rs.getString("pay_method"));
        item.setAmount(rs.getBigDecimal("amount"));
        item.setStatus(rs.getString("status"));
        item.setThirdTradeNo(rs.getString("third_trade_no"));
        item.setPayUrl(rs.getString("pay_url"));
        item.setPaidAt(rs.getTimestamp("paid_at"));
        item.setCreatedAt(rs.getTimestamp("created_at"));
        item.setUpdatedAt(rs.getTimestamp("updated_at"));
        return item;
    }

    private AdminWithdrawalResponse mapWithdrawal(ResultSet rs) throws java.sql.SQLException {
        AdminWithdrawalResponse item = new AdminWithdrawalResponse();
        item.setId(rs.getLong("id"));
        item.setOrderNo(rs.getString("order_no"));
        item.setUserId(rs.getLong("user_id"));
        item.setUsername(rs.getString("username"));
        item.setRealName(rs.getString("real_name"));
        item.setAccount(rs.getString("account"));
        item.setAmount(rs.getBigDecimal("amount"));
        item.setActualAmount(rs.getBigDecimal("actual_amount"));
        item.setStatus(rs.getString("status"));
        item.setCreatedAt(rs.getTimestamp("created_at"));
        item.setUpdatedAt(rs.getTimestamp("updated_at"));
        return item;
    }

    private long count(String sql) {
        return count(sql, new ArrayList<Object>());
    }

    private long count(String sql, List<Object> args) {
        Long count = jdbcTemplate.queryForObject(sql, args.toArray(), Long.class);
        return count == null ? 0 : count;
    }

    private BigDecimal sum(String sql) {
        BigDecimal sum = jdbcTemplate.queryForObject(sql, BigDecimal.class);
        return sum == null ? BigDecimal.ZERO : sum;
    }

    private String config(String key) {
        List<String> list = jdbcTemplate.query(
                "SELECT config_value FROM app_config WHERE config_key = ? LIMIT 1",
                (rs, rowNum) -> rs.getString("config_value"),
                key
        );
        return list.isEmpty() ? "" : list.get(0);
    }

    private String configOrEnv(String key, String envName) {
        String value = config(key);
        return StringUtils.hasText(value) ? value : env(envName);
    }

    private String env(String name) {
        String value = System.getenv(name);
        return value == null ? "" : value.trim();
    }

    private Integer booleanConfig(String key, String envName, boolean defaultValue) {
        String value = configOrEnv(key, envName);
        if (!StringUtils.hasText(value)) {
            return defaultValue ? 1 : 0;
        }
        String normalized = value.trim().toLowerCase(java.util.Locale.ROOT);
        return "1".equals(normalized) || "true".equals(normalized) || "yes".equals(normalized) ? 1 : 0;
    }

    private String enabledValue(Integer enabled) {
        return enabled != null && enabled == 1 ? "1" : "0";
    }

    private String stringOrDefault(String value, String defaultValue) {
        return StringUtils.hasText(value) ? value : defaultValue;
    }

    private String maskSecret(String value) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        String trimmed = value.trim();
        if (trimmed.length() <= 8) {
            return "******";
        }
        return trimmed.substring(0, 4) + "******" + trimmed.substring(trimmed.length() - 4);
    }

    private boolean isMasked(String value) {
        return StringUtils.hasText(value) && value.contains("******");
    }

    private void saveSecretConfig(String key, String value) {
        if (isMasked(value)) {
            return;
        }
        saveConfig(key, value);
    }

    private void saveConfig(String key, String value) {
        jdbcTemplate.update(
                "INSERT INTO app_config (config_key, config_value, updated_at) VALUES (?, ?, NOW()) " +
                        "ON DUPLICATE KEY UPDATE config_value = VALUES(config_value), updated_at = NOW()",
                key,
                value == null ? "" : value.trim()
        );
    }

    private static class QueryParts {
        private String sql;
        private final List<Object> args = new ArrayList<Object>();
    }
}
