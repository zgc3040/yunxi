package com.yunxi.ai.module.user;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.ArrayList;
import com.yunxi.ai.module.user.dto.ProfileMenuResponse;
import com.yunxi.ai.module.user.dto.AgentCustomersResponse;
import com.yunxi.ai.module.user.dto.AgentFanRecordResponse;
import com.yunxi.ai.module.user.dto.AgentFansResponse;

@Repository
public class UserRepository {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String USER_COLUMNS = "id, username, mobile, email, nickname, avatar_url, password_hash, " +
            "member_level, member_expire_time, agent_level, agent_expire_time, alipay_real_name, alipay_account, remain_generate_count, status, created_at";

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<UserAccount> rowMapper = (rs, rowNum) -> {
        UserAccount user = new UserAccount();
        user.setId(rs.getLong("id"));
        user.setUsername(rs.getString("username"));
        user.setMobile(rs.getString("mobile"));
        user.setEmail(rs.getString("email"));
        user.setNickname(rs.getString("nickname"));
        user.setAvatarUrl(rs.getString("avatar_url"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setMemberLevel(displayMemberLevel(rs.getString("member_level")));
        Timestamp memberExpireTime = rs.getTimestamp("member_expire_time");
        user.setIsMember(isActiveMember(rs.getString("member_level"), memberExpireTime) ? 1 : 0);
        if (memberExpireTime != null) {
            user.setMemberExpireTime(memberExpireTime.toLocalDateTime().format(DATE_TIME_FORMATTER));
        }
        user.setAgentLevel(rs.getString("agent_level"));
        Timestamp agentExpireTime = rs.getTimestamp("agent_expire_time");
        user.setIsAgent(isActiveAgent(rs.getString("agent_level"), agentExpireTime) ? 1 : 0);
        if (agentExpireTime != null) {
            user.setAgentExpireTime(agentExpireTime.toLocalDateTime().format(DATE_TIME_FORMATTER));
        }
        user.setAlipayRealName(rs.getString("alipay_real_name"));
        user.setAlipayAccount(rs.getString("alipay_account"));
        user.setRemainGenerateCount(rs.getInt("remain_generate_count"));
        user.setStatus(rs.getInt("status"));
        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) {
            user.setCreatedAt(createdAt.toLocalDateTime().format(DATE_TIME_FORMATTER));
        }
        return user;
    };

    public UserRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public UserAccount findByUsername(String username) {
        List<UserAccount> users = jdbcTemplate.query(
                "SELECT " + USER_COLUMNS + " FROM sys_user WHERE username = ? LIMIT 1",
                rowMapper,
                username
        );
        return users.isEmpty() ? null : users.get(0);
    }

    public UserAccount findByLoginAccount(String account) {
        List<UserAccount> users = jdbcTemplate.query(
                "SELECT " + USER_COLUMNS + " FROM sys_user WHERE username = ? OR email = ? OR mobile = ? LIMIT 1",
                rowMapper,
                account,
                account,
                account
        );
        return users.isEmpty() ? null : users.get(0);
    }

    public UserAccount findByMobile(String mobile) {
        List<UserAccount> users = jdbcTemplate.query(
                "SELECT " + USER_COLUMNS + " FROM sys_user WHERE mobile = ? LIMIT 1",
                rowMapper,
                mobile
        );
        return users.isEmpty() ? null : users.get(0);
    }

    public UserAccount findById(Long userId) {
        List<UserAccount> users = jdbcTemplate.query(
                "SELECT " + USER_COLUMNS + " FROM sys_user WHERE id = ? LIMIT 1",
                rowMapper,
                userId
        );
        return users.isEmpty() ? null : users.get(0);
    }

    public boolean existsByUsername(String username) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_user WHERE username = ?",
                Integer.class,
                username
        );
        return count != null && count > 0;
    }

    public boolean existsByUsernameExceptUser(String username, Long userId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_user WHERE username = ? AND id <> ?",
                Integer.class,
                username,
                userId
        );
        return count != null && count > 0;
    }

    public boolean existsByEmail(String email) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_user WHERE email = ?",
                Integer.class,
                email
        );
        return count != null && count > 0;
    }

    public boolean existsByMobile(String mobile) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_user WHERE mobile = ?",
                Integer.class,
                mobile
        );
        return count != null && count > 0;
    }

    public boolean existsByEmailExceptUser(String email, Long userId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_user WHERE email = ? AND id <> ?",
                Integer.class,
                email,
                userId
        );
        return count != null && count > 0;
    }

    public boolean existsByMobileExceptUser(String mobile, Long userId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_user WHERE mobile = ? AND id <> ?",
                Integer.class,
                mobile,
                userId
        );
        return count != null && count > 0;
    }

    public UserAccount createUser(String username, String passwordHash, int initialGenerateCount) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO sys_user (username, nickname, password_hash, member_level, total_generate_count, remain_generate_count, status) VALUES (?, ?, ?, 'FREE', 0, ?, 1)",
                    Statement.RETURN_GENERATED_KEYS
            );
            statement.setString(1, username);
            statement.setString(2, username);
            statement.setString(3, passwordHash);
            statement.setInt(4, initialGenerateCount);
            return statement;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key == null) {
            return findByUsername(username);
        }

        UserAccount user = new UserAccount();
        user.setId(key.longValue());
        user.setUsername(username);
        user.setMobile(null);
        user.setNickname(username);
        user.setAvatarUrl(null);
        user.setPasswordHash(passwordHash);
        user.setMemberLevel("FREE");
        user.setIsMember(0);
        user.setMemberExpireTime(null);
        user.setAgentLevel(null);
        user.setIsAgent(0);
        user.setAgentExpireTime(null);
        user.setRemainGenerateCount(initialGenerateCount);
        user.setStatus(1);
        return user;
    }

    public UserAccount createEmailUser(String username, String email, String passwordHash, int initialGenerateCount) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO sys_user (username, email, nickname, password_hash, member_level, total_generate_count, remain_generate_count, status) VALUES (?, ?, ?, ?, 'FREE', 0, ?, 1)",
                    Statement.RETURN_GENERATED_KEYS
            );
            statement.setString(1, username);
            statement.setString(2, email);
            statement.setString(3, username);
            statement.setString(4, passwordHash);
            statement.setInt(5, initialGenerateCount);
            return statement;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key == null) {
            return findByUsername(username);
        }

        UserAccount user = new UserAccount();
        user.setId(key.longValue());
        user.setUsername(username);
        user.setMobile(null);
        user.setEmail(email);
        user.setNickname(username);
        user.setAvatarUrl(null);
        user.setPasswordHash(passwordHash);
        user.setMemberLevel("FREE");
        user.setIsMember(0);
        user.setMemberExpireTime(null);
        user.setAgentLevel(null);
        user.setIsAgent(0);
        user.setAgentExpireTime(null);
        user.setRemainGenerateCount(initialGenerateCount);
        user.setStatus(1);
        return user;
    }

    public UserAccount createMobileUser(String username, String mobile, String passwordHash, int initialGenerateCount) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO sys_user (username, mobile, nickname, password_hash, member_level, total_generate_count, remain_generate_count, status) VALUES (?, ?, ?, ?, 'FREE', 0, ?, 1)",
                    Statement.RETURN_GENERATED_KEYS
            );
            statement.setString(1, username);
            statement.setString(2, mobile);
            statement.setString(3, username);
            statement.setString(4, passwordHash);
            statement.setInt(5, initialGenerateCount);
            return statement;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key == null) {
            return findByUsername(username);
        }

        UserAccount user = new UserAccount();
        user.setId(key.longValue());
        user.setUsername(username);
        user.setMobile(mobile);
        user.setEmail(null);
        user.setNickname(username);
        user.setAvatarUrl(null);
        user.setPasswordHash(passwordHash);
        user.setMemberLevel("FREE");
        user.setIsMember(0);
        user.setMemberExpireTime(null);
        user.setAgentLevel(null);
        user.setIsAgent(0);
        user.setAgentExpireTime(null);
        user.setRemainGenerateCount(initialGenerateCount);
        user.setStatus(1);
        return user;
    }

    public void updateLastLoginAt(Long userId) {
        jdbcTemplate.update("UPDATE sys_user SET last_login_at = NOW(), updated_at = NOW() WHERE id = ?", userId);
    }

    public void updatePassword(Long userId, String passwordHash) {
        jdbcTemplate.update("UPDATE sys_user SET password_hash = ?, updated_at = NOW() WHERE id = ?", passwordHash, userId);
    }

    public void updateNickname(Long userId, String nickname) {
        jdbcTemplate.update("UPDATE sys_user SET nickname = ?, updated_at = NOW() WHERE id = ?", nickname, userId);
    }

    public void updateUsername(Long userId, String username) {
        jdbcTemplate.update("UPDATE sys_user SET username = ?, nickname = ?, updated_at = NOW() WHERE id = ?", username, username, userId);
    }

    public void updateAvatarUrl(Long userId, String avatarUrl) {
        jdbcTemplate.update("UPDATE sys_user SET avatar_url = ?, updated_at = NOW() WHERE id = ?", avatarUrl, userId);
    }

    public void updateEmail(Long userId, String email) {
        jdbcTemplate.update("UPDATE sys_user SET email = ?, updated_at = NOW() WHERE id = ?", email, userId);
    }

    public void updateMobile(Long userId, String mobile) {
        jdbcTemplate.update("UPDATE sys_user SET mobile = ?, updated_at = NOW() WHERE id = ?", mobile, userId);
    }

    public void updateAlipayAccount(Long userId, String realName, String account) {
        jdbcTemplate.update(
                "UPDATE sys_user SET alipay_real_name = ?, alipay_account = ?, updated_at = NOW() WHERE id = ?",
                realName,
                account,
                userId
        );
    }

    public void clearEmail(Long userId) {
        jdbcTemplate.update("UPDATE sys_user SET email = NULL, updated_at = NOW() WHERE id = ?", userId);
    }

    public boolean consumeGenerateCount(Long userId) {
        int updated = jdbcTemplate.update(
                "UPDATE sys_user SET remain_generate_count = remain_generate_count - 1, " +
                        "total_generate_count = total_generate_count + 1, updated_at = NOW() " +
                        "WHERE id = ? AND remain_generate_count > 0",
                userId
        );
        return updated > 0;
    }

    public List<ProfileMenuResponse> findProfileMenus() {
        return jdbcTemplate.query(
                "SELECT code, name, icon, action_type, action_value FROM profile_menu WHERE enabled = 1 ORDER BY sort_order ASC, id ASC",
                (rs, rowNum) -> {
                    ProfileMenuResponse menu = new ProfileMenuResponse();
                    menu.setCode(rs.getString("code"));
                    menu.setName(rs.getString("name"));
                    menu.setIcon(rs.getString("icon"));
                    menu.setActionType(rs.getString("action_type"));
                    menu.setActionValue(rs.getString("action_value"));
                    return menu;
                }
        );
    }

    public Long findActiveAgentIdByInviteCode(String inviteCode) {
        List<Long> userIds = jdbcTemplate.query(
                "SELECT id FROM sys_user WHERE invite_code = ? AND agent_level IS NOT NULL AND agent_level <> '' " +
                        "AND (agent_expire_time IS NULL OR agent_expire_time > NOW()) LIMIT 1",
                (rs, rowNum) -> rs.getLong("id"),
                inviteCode
        );
        return userIds.isEmpty() ? null : userIds.get(0);
    }

    public void bindInviter(Long userId, Long inviterUserId) {
        if (userId == null || inviterUserId == null || userId.equals(inviterUserId)) {
            return;
        }
        jdbcTemplate.update(
                "UPDATE sys_user SET inviter_user_id = ?, updated_at = NOW() WHERE id = ? AND inviter_user_id IS NULL",
                inviterUserId,
                userId
        );
    }

    public String findInviteCode(Long userId) {
        List<String> codes = jdbcTemplate.query(
                "SELECT invite_code FROM sys_user WHERE id = ? LIMIT 1",
                (rs, rowNum) -> rs.getString("invite_code"),
                userId
        );
        return codes.isEmpty() ? null : codes.get(0);
    }

    public boolean inviteCodeExists(String inviteCode) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_user WHERE invite_code = ?",
                Integer.class,
                inviteCode
        );
        return count != null && count > 0;
    }

    public void updateInviteCode(Long userId, String inviteCode) {
        jdbcTemplate.update("UPDATE sys_user SET invite_code = ?, updated_at = NOW() WHERE id = ?", inviteCode, userId);
    }

    public int countInvitedCustomers(Long userId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_user WHERE inviter_user_id = ?",
                Integer.class,
                userId
        );
        return count == null ? 0 : count;
    }

    public BigDecimal totalAgentIncome(Long userId) {
        BigDecimal value = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(commission_amount), 0) FROM agent_commission_record WHERE agent_user_id = ?",
                BigDecimal.class,
                userId
        );
        return value == null ? BigDecimal.ZERO : value;
    }

    public BigDecimal withdrawableAgentIncome(Long userId) {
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

    public AgentFansResponse agentFans(Long agentUserId, String status) {
        String normalizedStatus = status == null ? "" : status.trim().toUpperCase();
        QueryParts query = buildFansQuery(agentUserId, normalizedStatus);
        List<AgentFanRecordResponse> records = jdbcTemplate.query(query.sql, query.args.toArray(), (rs, rowNum) -> mapFanRecord(rs));

        AgentFansResponse response = new AgentFansResponse();
        AgentCustomerSummary summary = agentCustomerSummary(agentUserId);
        response.setTotalFans(summary.totalCustomers);
        response.setPaidFans(summary.paidCustomers);
        response.setTotalOrderAmount(summary.totalOrderAmount);
        response.setTotalCommissionAmount(summary.totalCommissionAmount);
        response.setRecords(records);
        return response;
    }

    public AgentCustomersResponse agentCustomers(Long agentUserId) {
        QueryParts query = buildFansQuery(agentUserId, "");
        List<AgentFanRecordResponse> records = jdbcTemplate.query(query.sql, query.args.toArray(), (rs, rowNum) -> mapFanRecord(rs));

        AgentCustomersResponse response = new AgentCustomersResponse();
        AgentCustomerSummary summary = agentCustomerSummary(agentUserId);
        response.setTotalCustomers(summary.totalCustomers);
        response.setPaidCustomers(summary.paidCustomers);
        response.setTotalOrderAmount(summary.totalOrderAmount);
        response.setTotalCommissionAmount(summary.totalCommissionAmount);
        response.setRecords(records);
        return response;
    }

    private AgentCustomerSummary agentCustomerSummary(Long agentUserId) {
        return jdbcTemplate.query(
                "SELECT COUNT(DISTINCT u.id) AS total_customers, " +
                        "COUNT(DISTINCT CASE WHEN c.id IS NOT NULL THEN u.id END) AS paid_customers, " +
                        "COALESCE(SUM(c.order_amount), 0) AS total_order_amount, " +
                        "COALESCE(SUM(c.commission_amount), 0) AS total_commission_amount " +
                        "FROM sys_user u " +
                        "LEFT JOIN agent_commission_record c ON c.buyer_user_id = u.id " +
                        "AND c.agent_user_id = ? AND COALESCE(c.package_id, -1) <> 0 " +
                        "WHERE u.inviter_user_id = ?",
                rs -> {
                    AgentCustomerSummary summary = new AgentCustomerSummary();
                    if (rs.next()) {
                        summary.totalCustomers = rs.getInt("total_customers");
                        summary.paidCustomers = rs.getInt("paid_customers");
                        summary.totalOrderAmount = rs.getBigDecimal("total_order_amount");
                        summary.totalCommissionAmount = rs.getBigDecimal("total_commission_amount");
                    }
                    return summary;
                },
                agentUserId,
                agentUserId
        );
    }

    private int countPaidInvitedCustomers(Long agentUserId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(DISTINCT buyer_user_id) FROM agent_commission_record WHERE agent_user_id = ? AND COALESCE(package_id, -1) <> 0",
                Integer.class,
                agentUserId
        );
        return count == null ? 0 : count;
    }

    private BigDecimal totalInvitedOrderAmount(Long agentUserId) {
        BigDecimal value = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(order_amount), 0) FROM agent_commission_record WHERE agent_user_id = ? AND COALESCE(package_id, -1) <> 0",
                BigDecimal.class,
                agentUserId
        );
        return value == null ? BigDecimal.ZERO : value;
    }

    private BigDecimal totalInvitedCommissionAmount(Long agentUserId) {
        BigDecimal value = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(commission_amount), 0) FROM agent_commission_record WHERE agent_user_id = ? AND COALESCE(package_id, -1) <> 0",
                BigDecimal.class,
                agentUserId
        );
        return value == null ? BigDecimal.ZERO : value;
    }

    private QueryParts buildFansQuery(Long agentUserId, String status) {
        QueryParts query = new QueryParts();
        query.sql = "SELECT u.id, u.username, u.mobile, u.email, u.nickname, u.avatar_url, u.member_level, mp.name AS member_package_name, u.member_expire_time, " +
                "u.agent_level, u.agent_expire_time, u.created_at, " +
                "COUNT(c.id) AS paid_order_count, COALESCE(SUM(c.order_amount), 0) AS total_order_amount, " +
                "COALESCE(SUM(c.commission_amount), 0) AS total_commission_amount " +
                "FROM sys_user u LEFT JOIN agent_commission_record c ON c.buyer_user_id = u.id AND c.agent_user_id = ? AND COALESCE(c.package_id, -1) <> 0 " +
                "LEFT JOIN member_package mp ON u.member_level = CONCAT('PACKAGE_', mp.id) " +
                "WHERE u.inviter_user_id = ?";
        query.args.add(agentUserId);
        query.args.add(agentUserId);
        if ("PAID".equals(status)) {
            query.sql += " AND EXISTS (SELECT 1 FROM agent_commission_record pc WHERE pc.agent_user_id = ? AND pc.buyer_user_id = u.id AND COALESCE(pc.package_id, -1) <> 0)";
            query.args.add(agentUserId);
        } else if ("UNPAID".equals(status)) {
            query.sql += " AND NOT EXISTS (SELECT 1 FROM agent_commission_record pc WHERE pc.agent_user_id = ? AND pc.buyer_user_id = u.id AND COALESCE(pc.package_id, -1) <> 0)";
            query.args.add(agentUserId);
        }
        query.sql += " GROUP BY u.id, u.username, u.mobile, u.email, u.nickname, u.avatar_url, u.member_level, mp.name, u.member_expire_time, " +
                "u.agent_level, u.agent_expire_time, u.created_at ORDER BY u.created_at DESC, u.id DESC LIMIT 200";
        return query;
    }

    private AgentFanRecordResponse mapFanRecord(ResultSet rs) throws SQLException {
        AgentFanRecordResponse item = new AgentFanRecordResponse();
        item.setUserId(rs.getLong("id"));
        item.setAccount(displayAccount(rs.getString("mobile"), rs.getString("email"), rs.getString("username")));
        item.setNickname(rs.getString("nickname"));
        item.setAvatarUrl(rs.getString("avatar_url"));
        Timestamp memberExpireTime = rs.getTimestamp("member_expire_time");
        item.setIsMember(isActiveMember(rs.getString("member_level"), memberExpireTime) ? 1 : 0);
        item.setMemberLevel(displayMemberLevel(rs.getString("member_level"), rs.getString("member_package_name")));
        Timestamp agentExpireTime = rs.getTimestamp("agent_expire_time");
        item.setIsAgent(isActiveAgent(rs.getString("agent_level"), agentExpireTime) ? 1 : 0);
        Timestamp createdAt = rs.getTimestamp("created_at");
        item.setCreatedAt(createdAt == null ? null : createdAt.toLocalDateTime().format(DATE_TIME_FORMATTER));
        item.setPaidOrderCount(rs.getInt("paid_order_count"));
        item.setTotalOrderAmount(rs.getBigDecimal("total_order_amount"));
        item.setTotalCommissionAmount(rs.getBigDecimal("total_commission_amount"));
        return item;
    }

    private String displayAccount(String mobile, String email, String username) {
        if (mobile != null && !mobile.trim().isEmpty()) {
            return mobile;
        }
        if (email != null && !email.trim().isEmpty()) {
            return email;
        }
        return username;
    }

    private static class QueryParts {
        private String sql;
        private final List<Object> args = new ArrayList<Object>();
    }

    private static class AgentCustomerSummary {
        private Integer totalCustomers = 0;
        private Integer paidCustomers = 0;
        private BigDecimal totalOrderAmount = BigDecimal.ZERO;
        private BigDecimal totalCommissionAmount = BigDecimal.ZERO;
    }

    private boolean isActiveMember(String memberLevel, Timestamp expireTime) {
        if (memberLevel == null || "FREE".equalsIgnoreCase(memberLevel)) {
            return false;
        }
        return expireTime == null || expireTime.after(new java.util.Date());
    }

    private boolean isActiveAgent(String agentLevel, Timestamp expireTime) {
        if (agentLevel == null || agentLevel.trim().isEmpty()) {
            return false;
        }
        return expireTime == null || expireTime.after(new java.util.Date());
    }

    private String displayMemberLevel(String memberLevel) {
        return displayMemberLevel(memberLevel, null);
    }

    private String displayMemberLevel(String memberLevel, String packageName) {
        if (memberLevel == null || !memberLevel.startsWith("PACKAGE_")) {
            return memberLevel;
        }
        if (packageName != null && !packageName.trim().isEmpty()) {
            return packageName;
        }
        try {
            Long packageId = Long.valueOf(memberLevel.substring("PACKAGE_".length()));
            List<String> names = jdbcTemplate.query(
                    "SELECT name FROM member_package WHERE id = ? LIMIT 1",
                    (rs, rowNum) -> rs.getString("name"),
                    packageId
            );
            return names.isEmpty() ? memberLevel : names.get(0);
        } catch (NumberFormatException ex) {
            return memberLevel;
        }
    }
}
