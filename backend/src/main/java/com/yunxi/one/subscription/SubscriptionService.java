package com.yunxi.one.subscription;

import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import com.yunxi.one.auth.dto.QuotaView;
import com.yunxi.one.common.api.BusinessException;
import com.yunxi.one.payment.AlipayService;
import com.yunxi.one.payment.WxPayService;
import com.yunxi.one.quota.QuotaService;
import com.yunxi.one.subscription.domain.SubscriptionPlan;
import com.yunxi.one.subscription.domain.UserOrder;
import com.yunxi.one.subscription.dto.MonthlyRefreshInfoView;
import com.yunxi.one.subscription.dto.SubscriptionOrderView;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static com.yunxi.one.common.util.DateTimeUtils.toOffsetDateTime;

@Service
public class SubscriptionService {

    private static final Logger log = LoggerFactory.getLogger(SubscriptionService.class);

    private final JdbcTemplate jdbcTemplate;
    private final QuotaService quotaService;
    private final AdminPlatformConfigService platformConfigService;
    private final AlipayService alipayService;
    private final WxPayService wxPayService;

    private final RowMapper<UserOrder> orderRowMapper = (rs, rowNum) -> new UserOrder(
            rs.getLong("id"), rs.getLong("user_id"), rs.getString("package_type"),
            rs.getBigDecimal("amount"), safeInt(rs.getLong("remaining_quota")),
            rs.getInt("validity_days"), rs.getString("pay_status"), rs.getString("order_no"),
            rs.getString("pay_method"), rs.getString("transaction_id"),
            toOffsetDateTime(rs.getTimestamp("pay_time")),
            toOffsetDateTime(rs.getTimestamp("create_time")));

    private final RowMapper<SubscriptionPlan> planRowMapper = (rs, rowNum) -> new SubscriptionPlan(
            String.valueOf(rs.getLong("id")), rs.getString("plan_name"), rs.getString("description"),
            rs.getBigDecimal("price"), safeInt(rs.getLong("quota_tokens")), rs.getInt("validity_days"),
            rs.getString("left_label"),
            rs.getInt("sort_order") % 10 == 2, rs.getString("allowed_features"),
            rs.getString("right_label"));

    public SubscriptionService(JdbcTemplate jdbcTemplate, QuotaService quotaService,
                               AdminPlatformConfigService platformConfigService,
                               AlipayService alipayService,
                               WxPayService wxPayService) {
        this.jdbcTemplate = jdbcTemplate;
        this.quotaService = quotaService;
        this.platformConfigService = platformConfigService;
        this.alipayService = alipayService;
        this.wxPayService = wxPayService;
    }

    public List<SubscriptionPlan> listPlans() {
        return jdbcTemplate.query("""
                SELECT id, plan_name, description, price, quota_tokens, validity_days, left_label, right_label, sort_order, allowed_features
                FROM membership_plan
                WHERE is_deleted = 0 AND enabled = 1 AND plan_type = 'MEMBER'
                ORDER BY sort_order ASC, id ASC
                """, planRowMapper);
    }

    /**
     * Create a pending order and return the Alipay payment form HTML.
     */
    @Transactional
    public PaymentStart createAlipayOrder(Long userId, String planCode, String quitUrl, String returnUrl) {
        SubscriptionPlan plan = findPlan(planCode);
        if (plan == null) {
            throw new BusinessException(40421, "订阅套餐未找到");
        }

        String orderNo = generateOrderNo();
        OffsetDateTime now = OffsetDateTime.now();

        // Insert order with PENDING status
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                    INSERT INTO user_order(user_id, package_type, amount, order_no, pay_method,
                        remaining_quota, validity_days, pay_status, create_time, update_time, is_deleted)
                    VALUES (?, ?, ?, ?, 'ALIPAY', ?, ?, 'PENDING', ?, ?, 0)
                    """, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, userId);
            ps.setString(2, plan.getName());
            ps.setBigDecimal(3, plan.getAmount());
            ps.setString(4, orderNo);
            ps.setInt(5, plan.getTokenQuota());
            ps.setInt(6, Math.max(0, plan.getValidityDays()));
            ps.setTimestamp(7, toTimestamp(now));
            ps.setTimestamp(8, toTimestamp(now));
            return ps;
        }, keyHolder);

        long orderId = keyHolder.getKey().longValue();
        log.info("Created pending order: id={}, orderNo={}, userId={}, amount={}",
                orderId, orderNo, userId, plan.getAmount());

        // Generate Alipay WAP payment form
        try {
            return new PaymentStart(orderNo,
                    alipayService.createWapPayment(orderNo, plan.getAmount(), plan.getName(), quitUrl, returnUrl));
        } catch (Exception e) {
            log.error("Failed to create Alipay payment for orderNo={}", orderNo, e);
            throw new BusinessException(50010, "创建支付失败，请稍后重试");
        }
    }

    /**
     * Handle Alipay async notification. Verify signature, update order, recharge quota.
     */
    @Transactional
    public void handleAlipayNotify(String outTradeNo, String tradeNo, String tradeStatus, String totalAmount) {
        if (!"TRADE_SUCCESS".equals(tradeStatus) && !"TRADE_FINISHED".equals(tradeStatus)) {
            log.info("Alipay notify: trade status is {}, not processing, outTradeNo={}", tradeStatus, outTradeNo);
            return;
        }
        UserOrder order = requirePaymentOrder(outTradeNo, "ALIPAY");
        java.math.BigDecimal actualAmount;
        try {
            actualAmount = new java.math.BigDecimal(totalAmount);
        } catch (RuntimeException exception) {
            throw new BusinessException(40091, "支付宝回调金额缺失或无效");
        }
        requireMatchingAmount(order, actualAmount);
        settleOrder(order, tradeNo, "支付宝充值：" + order.getPackageType());

        log.info("Alipay payment success: orderId={}, outTradeNo={}, tradeNo={}, userId={}, amount={}",
                order.getId(), outTradeNo, tradeNo, order.getUserId(), order.getAmount());
    }

    /**
     * Query order status from Alipay (for sync return verification).
     */
    @Transactional
    public SubscriptionOrderView queryAndSyncOrder(Long userId, String outTradeNo) {
        List<UserOrder> orders = jdbcTemplate.query(
                "SELECT id, user_id, package_type, amount, order_no, pay_method, transaction_id, " +
                "remaining_quota, validity_days, pay_status, pay_time, create_time " +
                "FROM user_order WHERE order_no = ? AND user_id = ? LIMIT 1",
                orderRowMapper, outTradeNo, userId);

        if (orders.isEmpty()) {
            throw new BusinessException(40422, "订单未找到");
        }

        UserOrder order = orders.get(0);

        // If still pending, query Alipay
        if ("PENDING".equals(order.getPayStatus())) {
            try {
                var response = alipayService.queryOrder(outTradeNo);
                if (response.isSuccess() &&
                        ("TRADE_SUCCESS".equals(response.getTradeStatus()) ||
                         "TRADE_FINISHED".equals(response.getTradeStatus()))) {
                    handleAlipayNotify(outTradeNo, response.getTradeNo(),
                            response.getTradeStatus(), response.getTotalAmount());
                    // Reload order
                    orders = jdbcTemplate.query(
                            "SELECT id, user_id, package_type, amount, order_no, pay_method, transaction_id, " +
                            "remaining_quota, validity_days, pay_status, pay_time, create_time " +
                            "FROM user_order WHERE order_no = ? AND user_id = ? LIMIT 1",
                            orderRowMapper, outTradeNo, userId);
                    order = orders.isEmpty() ? order : orders.get(0);
                }
            } catch (Exception e) {
                log.warn("Failed to query Alipay order status for outTradeNo={}", outTradeNo, e);
            }
        }

        QuotaView quota = quotaService.getUserQuota(userId);
        return new SubscriptionOrderView(order, quota);
    }

    public List<SubscriptionOrderView> listUserOrders(Long userId) {
        List<UserOrder> orders = jdbcTemplate.query("""
                SELECT id, user_id, package_type, amount, order_no, pay_method, transaction_id,
                       remaining_quota, validity_days, pay_status, pay_time, create_time
                FROM user_order
                WHERE user_id = ? AND is_deleted = 0
                ORDER BY id DESC
                LIMIT 20
                """, orderRowMapper, userId);
        QuotaView quota = quotaService.getUserQuota(userId);
        return orders.stream().map(order -> new SubscriptionOrderView(order, quota)).toList();
    }

    public MonthlyRefreshInfoView getMonthlyRefreshInfo() {
        boolean enabled = platformConfigService.getBooleanConfig("membership", "monthlyQuotaRefreshEnabled", false);
        int amount = platformConfigService.getIntConfig("membership", "monthlyQuotaRefreshAmount", 50000);
        return new MonthlyRefreshInfoView(enabled, amount);
    }

    public String getPurchaseNotice() {
        return platformConfigService.findConfigValue("content", "purchaseNotice")
                .filter(v -> !v.isBlank())
                .orElse("");
    }

    // ─── WeChat Pay ────────────────────────────────────────────────

    /**
     * Create a pending order and return the WeChat Pay H5 redirect URL.
     */
    @Transactional
    public PaymentStart createWxPayOrder(Long userId, String planCode, String clientIp, String userAgent) {
        SubscriptionPlan plan = findPlan(planCode);
        if (plan == null) {
            throw new BusinessException(40421, "订阅套餐未找到");
        }

        String orderNo = generateOrderNo();
        OffsetDateTime now = OffsetDateTime.now();

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                    INSERT INTO user_order(user_id, package_type, amount, order_no, pay_method,
                        remaining_quota, validity_days, pay_status, create_time, update_time, is_deleted)
                    VALUES (?, ?, ?, ?, 'WECHAT', ?, ?, 'PENDING', ?, ?, 0)
                    """, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, userId);
            ps.setString(2, plan.getName());
            ps.setBigDecimal(3, plan.getAmount());
            ps.setString(4, orderNo);
            ps.setInt(5, plan.getTokenQuota());
            ps.setInt(6, Math.max(0, plan.getValidityDays()));
            ps.setTimestamp(7, toTimestamp(now));
            ps.setTimestamp(8, toTimestamp(now));
            return ps;
        }, keyHolder);

        long orderId = keyHolder.getKey().longValue();
        log.info("Created pending WeChat Pay order: id={}, orderNo={}, userId={}, amount={}",
                orderId, orderNo, userId, plan.getAmount());

        try {
            return new PaymentStart(orderNo,
                    wxPayService.createH5Payment(orderNo, plan.getAmount(), plan.getName(), clientIp, userAgent));
        } catch (Exception e) {
            log.error("Failed to create WeChat Pay order for orderNo={}", orderNo, e);
            throw new BusinessException(50010, "创建微信支付失败，请稍后重试");
        }
    }

    /**
     * Handle WeChat Pay async notification.
     */
    @Transactional
    public void handleWxPayNotify(String outTradeNo, String transactionId, String tradeState, Integer payerTotal) {
        if (!"SUCCESS".equals(tradeState)) {
            log.info("WeChat Pay notify: trade state is {}, not processing, outTradeNo={}", tradeState, outTradeNo);
            return;
        }

        UserOrder order = requirePaymentOrder(outTradeNo, "WECHAT");
        if (payerTotal == null) {
            throw new BusinessException(40091, "微信支付回调金额缺失");
        }
        requireMatchingAmount(order, java.math.BigDecimal.valueOf(payerTotal).movePointLeft(2));
        settleOrder(order, transactionId, "微信支付充值：" + order.getPackageType());

        log.info("WeChat Pay success: orderId={}, outTradeNo={}, transactionId={}, userId={}, amount={}",
                order.getId(), outTradeNo, transactionId, order.getUserId(), order.getAmount());
    }

    /**
     * Query WeChat Pay order status and sync.
     */
    @Transactional
    public SubscriptionOrderView queryAndSyncWxOrder(Long userId, String outTradeNo) {
        List<UserOrder> orders = jdbcTemplate.query(
                "SELECT id, user_id, package_type, amount, order_no, pay_method, transaction_id, " +
                "remaining_quota, validity_days, pay_status, pay_time, create_time " +
                "FROM user_order WHERE order_no = ? AND user_id = ? LIMIT 1",
                orderRowMapper, outTradeNo, userId);

        if (orders.isEmpty()) {
            throw new BusinessException(40422, "订单未找到");
        }

        UserOrder order = orders.get(0);

        if ("PENDING".equals(order.getPayStatus())) {
            try {
                var transaction = wxPayService.queryOrder(outTradeNo);
                if ("SUCCESS".equals(transaction.getTradeState().name())) {
                    Integer payerTotal = transaction.getAmount() != null
                            ? transaction.getAmount().getPayerTotal() : null;
                    handleWxPayNotify(outTradeNo, transaction.getTransactionId(),
                            transaction.getTradeState().name(), payerTotal);
                    orders = jdbcTemplate.query(
                            "SELECT id, user_id, package_type, amount, order_no, pay_method, transaction_id, " +
                            "remaining_quota, validity_days, pay_status, pay_time, create_time " +
                            "FROM user_order WHERE order_no = ? AND user_id = ? LIMIT 1",
                            orderRowMapper, outTradeNo, userId);
                    order = orders.isEmpty() ? order : orders.get(0);
                }
            } catch (Exception e) {
                log.warn("Failed to query WeChat Pay order status for outTradeNo={}", outTradeNo, e);
            }
        }

        QuotaView quota = quotaService.getUserQuota(userId);
        return new SubscriptionOrderView(order, quota);
    }

    // ─── Private helpers ─────────────────────────────────────────

    private String generateOrderNo() {
        return "YUNXI" + System.currentTimeMillis() + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    private SubscriptionPlan findPlan(String planCode) {
        String cleanCode = planCode == null ? "" : planCode.trim().toUpperCase();
        if (cleanCode.matches("\\d+")) {
            return jdbcTemplate.query("""
                    SELECT id, plan_name, description, price, quota_tokens, validity_days, left_label, right_label, sort_order, allowed_features
                    FROM membership_plan
                    WHERE id = ? AND is_deleted = 0 AND enabled = 1 AND plan_type = 'MEMBER'
                    LIMIT 1
                    """, planRowMapper, Long.parseLong(cleanCode)).stream().findFirst().orElse(null);
        }
        return null;
    }

    private UserOrder requirePaymentOrder(String orderNo, String paymentMethod) {
        UserOrder order = jdbcTemplate.query(
                "SELECT id, user_id, package_type, amount, order_no, pay_method, transaction_id, " +
                        "remaining_quota, validity_days, pay_status, pay_time, create_time " +
                        "FROM user_order WHERE order_no = ? LIMIT 1",
                orderRowMapper, orderNo).stream().findFirst()
                .orElseThrow(() -> new BusinessException(40422, "支付订单不存在"));
        if (!paymentMethod.equals(order.getPayMethod())) {
            throw new BusinessException(40092, "支付渠道不匹配");
        }
        return order;
    }

    private void requireMatchingAmount(UserOrder order, java.math.BigDecimal actualAmount) {
        if (actualAmount == null || order.getAmount().compareTo(actualAmount) != 0) {
            throw new BusinessException(40091, "支付金额不匹配");
        }
    }

    private void settleOrder(UserOrder order, String transactionId, String reason) {
        if (transactionId == null || transactionId.isBlank()) {
            throw new BusinessException(40093, "支付流水号缺失");
        }
        if ("PAID".equals(order.getPayStatus())) {
            if (order.getTransactionId() == null || order.getTransactionId().equals(transactionId)) {
                return;
            }
            throw new BusinessException(40093, "订单已由其他支付流水完成");
        }
        if (!"PENDING".equals(order.getPayStatus())) {
            throw new BusinessException(40093, "订单状态不允许入账");
        }
        OffsetDateTime now = OffsetDateTime.now();
        OffsetDateTime expireAt = order.getValidityDays() <= 0 ? null : now.plusDays(order.getValidityDays());
        int updated = jdbcTemplate.update("""
                UPDATE user_order
                SET pay_status = 'PAID', transaction_id = ?, pay_time = ?, expire_time = ?, update_time = ?
                WHERE id = ? AND pay_status = 'PENDING'
                """, transactionId, toTimestamp(now), toTimestamp(expireAt), toTimestamp(now), order.getId());
        if (updated == 1) {
            quotaService.grantMembershipQuota(order.getUserId(), order.getQuotaAmount(), expireAt, reason);
        }
    }

    private static int safeInt(long value) {
        return value > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) value;
    }

    private static Timestamp toTimestamp(OffsetDateTime dateTime) {
        return dateTime == null ? null : Timestamp.from(dateTime.toInstant());
    }

    public record PaymentStart(String orderNo, String payload) {
    }
}
