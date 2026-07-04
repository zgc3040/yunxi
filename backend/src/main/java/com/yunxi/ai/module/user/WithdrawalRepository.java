package com.yunxi.ai.module.user;

import com.yunxi.ai.module.user.dto.WithdrawalOrderResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Repository
public class WithdrawalRepository {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final JdbcTemplate jdbcTemplate;

    public WithdrawalRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public BigDecimal withdrawableIncome(Long userId) {
        BigDecimal value = jdbcTemplate.queryForObject(
                "SELECT GREATEST(" +
                        "(SELECT COALESCE(SUM(commission_amount), 0) FROM agent_commission_record WHERE agent_user_id = ? AND status = 'SETTLED') - " +
                        "(SELECT COALESCE(SUM(amount), 0) FROM agent_withdrawal_order WHERE user_id = ? AND status IN ('PENDING_REVIEW', 'PENDING_PAYMENT', 'SUCCESS')), 0)",
                BigDecimal.class,
                userId,
                userId
        );
        return value == null ? BigDecimal.ZERO : value;
    }

    public BigDecimal totalWithdrawalAmount(Long userId) {
        BigDecimal value = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(amount), 0) FROM agent_withdrawal_order " +
                        "WHERE user_id = ? AND status IN ('PENDING_REVIEW', 'PENDING_PAYMENT', 'SUCCESS')",
                BigDecimal.class,
                userId
        );
        return value == null ? BigDecimal.ZERO : value;
    }

    public void createWithdrawal(String orderNo, UserAccount user, BigDecimal amount) {
        jdbcTemplate.update(
                "INSERT INTO agent_withdrawal_order (order_no, user_id, real_name, account, amount, actual_amount, status) " +
                        "VALUES (?, ?, ?, ?, ?, ?, 'PENDING_REVIEW')",
                orderNo,
                user.getId(),
                user.getAlipayRealName(),
                user.getAlipayAccount(),
                amount,
                amount
        );
    }

    /**
     * 安全修复：在事务内锁住用户已结算佣金记录行，串行化并发提现，防止超额提现。
     * ponytail: 持锁期间其他并发提现请求阻塞，校验金额读取的是持锁后的最新值。
     * 升级路径是引入单独的 agent_balance 表 + 余额版本号，避免多行锁。
     */
    public void lockCommissionRecords(Long userId) {
        jdbcTemplate.query(
                "SELECT id FROM agent_commission_record WHERE agent_user_id = ? AND status = 'SETTLED' FOR UPDATE",
                rs -> { /* 只为持锁，不消费结果 */ },
                userId
        );
    }

    public List<WithdrawalOrderResponse> findUserWithdrawals(Long userId) {
        return findUserWithdrawals(userId, false);
    }

    public List<WithdrawalOrderResponse> findUserWithdrawals(Long userId, boolean all) {
        String limitSql = all ? "" : " LIMIT 3";
        return jdbcTemplate.query(
                "SELECT id, order_no, amount, actual_amount, status, created_at FROM agent_withdrawal_order " +
                        "WHERE user_id = ? ORDER BY created_at DESC, id DESC" + limitSql,
                (rs, rowNum) -> mapWithdrawal(rs),
                userId
        );
    }

    private WithdrawalOrderResponse mapWithdrawal(java.sql.ResultSet rs) throws java.sql.SQLException {
        WithdrawalOrderResponse item = new WithdrawalOrderResponse();
        item.setId(rs.getLong("id"));
        item.setOrderNo(rs.getString("order_no"));
        item.setAmount(rs.getBigDecimal("amount"));
        item.setActualAmount(rs.getBigDecimal("actual_amount"));
        item.setStatus(rs.getString("status"));
        Timestamp createdAt = rs.getTimestamp("created_at");
        item.setCreatedAt(createdAt == null ? null : createdAt.toLocalDateTime().format(DATE_TIME_FORMATTER));
        return item;
    }
}
