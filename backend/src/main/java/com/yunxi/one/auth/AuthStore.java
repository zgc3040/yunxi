package com.yunxi.one.auth;

import com.yunxi.one.auth.domain.AuthSession;
import com.yunxi.one.auth.domain.SmsCodeEntry;
import com.yunxi.one.auth.domain.UserAccount;
import com.yunxi.one.auth.domain.UserQuota;
import com.yunxi.one.common.security.UserRole;
import com.yunxi.one.sms.SmsScene;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Component;

import static com.yunxi.one.common.util.DateTimeUtils.toOffsetDateTime;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;

@Component
public class AuthStore {

    private final JdbcTemplate jdbcTemplate;
    private final RowMapper<UserAccount> userRowMapper = (rs, rowNum) -> {
        UserAccount user = new UserAccount(rs.getLong("id"), rs.getString("phone"), rs.getString("username"),
                rs.getString("password_hash"), rs.getString("nickname"), UserRole.valueOf(rs.getString("role")),
                rs.getString("register_source"), rs.getInt("status"), toOffsetDateTime(rs.getTimestamp("created_at")));
        user.setLastLoginAt(toOffsetDateTime(rs.getTimestamp("last_login_at")));
        try {
            user.setYouthMode(rs.getInt("youth_mode") == 1);
        } catch (java.sql.SQLException ignored) {
        }
        try {
            user.setStickerEnabled(rs.getInt("sticker_enabled") == 1);
        } catch (java.sql.SQLException ignored) {
        }
        return user;
    };
    private final RowMapper<UserQuota> quotaRowMapper = (rs, rowNum) -> new UserQuota(rs.getLong("user_id"),
            rs.getInt("total_quota"), rs.getInt("used_quota"), rs.getInt("remaining_quota"),
            rs.getInt("membership_remaining_quota"));
    private final RowMapper<SmsCodeEntry> smsCodeRowMapper = (rs, rowNum) -> new SmsCodeEntry(
            rs.getString("phone"), rs.getString("code"),
            SmsScene.valueOf(rs.getString("scene")), toOffsetDateTime(rs.getTimestamp("expires_at")));
    private final RowMapper<AuthSession> sessionRowMapper = (rs, rowNum) -> new AuthSession(
            rs.getString("token"), rs.getLong("user_id"), toOffsetDateTime(rs.getTimestamp("expires_at")));

    public AuthStore(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<SmsCodeEntry> findSmsCode(String phone, SmsScene scene) {
        return jdbcTemplate.query(
                "SELECT phone, code, scene, expires_at FROM sms_code WHERE phone = ? AND scene = ? LIMIT 1",
                smsCodeRowMapper, phone, scene.name()).stream().findFirst();
    }

    public void saveSmsCode(SmsCodeEntry entry, OffsetDateTime sentAt) {
        jdbcTemplate.update("""
                INSERT INTO sms_code(phone, scene, code, sent_at, expires_at)
                VALUES (?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    code = VALUES(code),
                    sent_at = VALUES(sent_at),
                    expires_at = VALUES(expires_at)
                """, entry.getPhone(), entry.getScene().name(), entry.getCode(),
                toTimestamp(sentAt), toTimestamp(entry.getExpiresAt()));
    }

    public void deleteSmsCode(String phone, SmsScene scene) {
        jdbcTemplate.update("DELETE FROM sms_code WHERE phone = ? AND scene = ?", phone, scene.name());
    }

    public Optional<OffsetDateTime> findLastSmsSentAt(String phone, SmsScene scene) {
        return jdbcTemplate.query("""
                SELECT sent_at FROM sms_code
                WHERE phone = ? AND scene = ?
                ORDER BY sent_at DESC
                LIMIT 1
                """, (rs, rowNum) -> toOffsetDateTime(rs.getTimestamp("sent_at")), phone, scene.name())
                .stream().findFirst();
    }

    public int getDailySmsCount(String phone, LocalDate date) {
        Integer count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM sms_code
                WHERE phone = ? AND DATE(sent_at) = ?
                """, Integer.class, phone, date);
        return count == null ? 0 : count;
    }

    public Optional<UserAccount> findUserByPhone(String phone) {
        return queryUser("SELECT * FROM sys_user WHERE phone = ? LIMIT 1", phone);
    }

    public Optional<UserAccount> findUserByUsername(String username) {
        return queryUser("SELECT * FROM sys_user WHERE username = ? LIMIT 1", username);
    }

    public Optional<UserAccount> findUserById(Long userId) {
        return queryUser("SELECT * FROM sys_user WHERE id = ? LIMIT 1", userId);
    }

    public java.util.List<UserAccount> listUsers() {
        return jdbcTemplate.query("SELECT * FROM sys_user ORDER BY id ASC", userRowMapper);
    }

    public String findActiveMembershipStatus(Long userId) {
        java.util.List<String> memberships = jdbcTemplate.query("""
                SELECT COALESCE(mp.plan_name, o.package_type) AS membership_status
                FROM user_order o
                LEFT JOIN membership_plan mp
                  ON o.package_type REGEXP '^[0-9]+$'
                 AND mp.id = CAST(o.package_type AS UNSIGNED)
                 AND mp.is_deleted = 0
                WHERE o.user_id = ?
                  AND o.pay_status = 'PAID'
                  AND o.is_deleted = 0
                  AND (o.expire_time IS NULL OR o.expire_time > NOW(3))
                ORDER BY o.expire_time IS NULL DESC, o.expire_time DESC, o.id DESC
                LIMIT 1
                """, (rs, rowNum) -> cleanMembershipStatus(rs.getString("membership_status")), userId);
        return memberships.stream().findFirst().orElse("非会员");
    }

    public UserAccount createPhoneUser(String phone, int defaultQuota, OffsetDateTime now) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        String nickname = "用户" + phone.substring(phone.length() - 4);
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO sys_user(phone, nickname, role, register_source, last_login_at, created_at, updated_at)
                    VALUES (?, ?, 'USER', 'PHONE_SMS', ?, ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, phone);
            statement.setString(2, nickname);
            statement.setTimestamp(3, toTimestamp(now));
            statement.setTimestamp(4, toTimestamp(now));
            statement.setTimestamp(5, toTimestamp(now));
            return statement;
        }, keyHolder);
        Long userId = keyHolder.getKey().longValue();
        jdbcTemplate.update("""
                INSERT INTO user_quota(user_id, total_quota, used_quota, remaining_quota)
                VALUES (?, ?, 0, ?)
                """, userId, defaultQuota, defaultQuota);
        return findUserById(userId).orElseThrow();
    }

    public UserAccount ensureAdminUser(String username, String passwordHash, OffsetDateTime now) {
        Optional<UserAccount> existing = findAnyAdmin();
        if (existing.isPresent()) {
            return existing.get();
        }
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO sys_user(username, password_hash, nickname, role, register_source, created_at, updated_at)
                    VALUES (?, ?, ?, 'ADMIN', 'ADMIN_CREATE', ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, username);
            statement.setString(2, passwordHash);
            statement.setString(3, "平台管理员");
            statement.setTimestamp(4, toTimestamp(now));
            statement.setTimestamp(5, toTimestamp(now));
            return statement;
        }, keyHolder);
        return findUserById(keyHolder.getKey().longValue()).orElseThrow();
    }

    public Optional<UserAccount> findAnyAdmin() {
        return jdbcTemplate.query("""
                SELECT * FROM sys_user
                WHERE role = 'ADMIN'
                ORDER BY id
                LIMIT 1
                """, userRowMapper).stream().findFirst();
    }

    public UserAccount updateUserProfile(Long userId, String phone, String nickname, int status,
                                         OffsetDateTime updatedAt) {
        jdbcTemplate.update("""
                UPDATE sys_user
                SET phone = ?, nickname = ?, status = ?, updated_at = ?
                WHERE id = ? AND role = 'USER'
                """, blankToNull(phone), blankToNull(nickname), status, toTimestamp(updatedAt), userId);
        return findUserById(userId).orElseThrow(() -> new IllegalStateException("User not found"));
    }

    public UserAccount updateAdminCredentials(Long adminId, String username, String passwordHash,
                                              OffsetDateTime updatedAt) {
        if (passwordHash == null || passwordHash.isBlank()) {
            jdbcTemplate.update("""
                    UPDATE sys_user
                    SET username = ?, updated_at = ?
                    WHERE id = ? AND role = 'ADMIN'
                    """, username, toTimestamp(updatedAt), adminId);
        } else {
            jdbcTemplate.update("""
                    UPDATE sys_user
                    SET username = ?, password_hash = ?, updated_at = ?
                    WHERE id = ? AND role = 'ADMIN'
                    """, username, passwordHash, toTimestamp(updatedAt), adminId);
        }
        return findUserById(adminId).orElseThrow(() -> new IllegalStateException("Admin user not found"));
    }

    public UserAccount updateYouthMode(Long userId, boolean youthMode, OffsetDateTime updatedAt) {
        jdbcTemplate.update("UPDATE sys_user SET youth_mode = ?, updated_at = ? WHERE id = ?",
                youthMode ? 1 : 0, toTimestamp(updatedAt), userId);
        return findUserById(userId).orElseThrow(() -> new IllegalStateException("User not found"));
    }

    public UserAccount updateStickerEnabled(Long userId, boolean stickerEnabled, OffsetDateTime updatedAt) {
        jdbcTemplate.update("UPDATE sys_user SET sticker_enabled = ?, updated_at = ? WHERE id = ?",
                stickerEnabled ? 1 : 0, toTimestamp(updatedAt), userId);
        return findUserById(userId).orElseThrow(() -> new IllegalStateException("User not found"));
    }

    public void updateLastLoginAt(Long userId, OffsetDateTime now) {
        jdbcTemplate.update("UPDATE sys_user SET last_login_at = ?, updated_at = ? WHERE id = ?",
                toTimestamp(now), toTimestamp(now), userId);
    }

    public UserQuota requireQuota(Long userId) {
        return queryQuota(userId).orElseThrow(() -> new IllegalStateException("Quota account is missing"));
    }

    public synchronized UserQuota ensureQuota(Long userId, int defaultQuota) {
        Optional<UserQuota> existing = queryQuota(userId);
        if (existing.isPresent()) {
            return existing.get();
        }
        int quota = Math.max(0, defaultQuota);
        jdbcTemplate.update("""
                INSERT INTO user_quota(user_id, total_quota, used_quota, remaining_quota)
                VALUES (?, ?, 0, ?)
                ON DUPLICATE KEY UPDATE
                    total_quota = total_quota,
                    used_quota = used_quota,
                    remaining_quota = remaining_quota
                """, userId, quota, quota);
        return requireQuota(userId);
    }

    public synchronized UserQuota replaceQuota(Long userId, UserQuota quota) {
        jdbcTemplate.update("""
                  UPDATE user_quota
                  SET total_quota = ?, used_quota = ?, remaining_quota = ?,
                      membership_remaining_quota = LEAST(membership_remaining_quota, ?),
                      version = version + 1
                  WHERE user_id = ?
                  """, quota.getTotalQuota(), quota.getUsedQuota(), quota.getRemainingQuota(),
                quota.getRemainingQuota(), userId);
        return requireQuota(userId);
    }

    public synchronized Optional<UserQuota> deductQuota(Long userId, int deductCount) {
        UserQuota before = requireQuota(userId);
        if (deductCount <= 0 || before.getRemainingQuota() < deductCount) {
            return Optional.empty();
        }
          int updated = jdbcTemplate.update("""
                  UPDATE user_quota
                  SET used_quota = used_quota + ?, remaining_quota = remaining_quota - ?,
                      membership_remaining_quota = GREATEST(0, membership_remaining_quota - ?),
                      version = version + 1
                  WHERE user_id = ? AND remaining_quota >= ?
                  """, deductCount, deductCount, deductCount, userId, deductCount);
        return updated > 0 ? queryQuota(userId) : Optional.empty();
    }

    public void saveSession(AuthSession session) {
        jdbcTemplate.update("""
                INSERT INTO auth_session(token, user_id, expires_at)
                VALUES (?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    user_id = VALUES(user_id),
                    expires_at = VALUES(expires_at)
                """, session.getToken(), session.getUserId(), toTimestamp(session.getExpiresAt()));
    }

    public Optional<AuthSession> findSession(String token) {
        return jdbcTemplate.query("""
                SELECT token, user_id, expires_at FROM auth_session
                WHERE token = ?
                LIMIT 1
                """, sessionRowMapper, token).stream().findFirst();
    }

    public void deleteSession(String token) {
        jdbcTemplate.update("DELETE FROM auth_session WHERE token = ?", token);
    }

    public void deleteSessionsByUserId(Long userId) {
        jdbcTemplate.update("DELETE FROM auth_session WHERE user_id = ?", userId);
    }

    public void deleteUser(Long userId) {
        jdbcTemplate.update("DELETE FROM user_quota WHERE user_id = ?", userId);
        jdbcTemplate.update("DELETE FROM auth_session WHERE user_id = ?", userId);
        jdbcTemplate.update("DELETE FROM invitation_record WHERE inviter_user_id = ?", userId);
        jdbcTemplate.update("DELETE FROM user_order WHERE user_id = ?", userId);
        jdbcTemplate.update("DELETE FROM sys_user WHERE id = ? AND role = 'USER'", userId);
    }

    private Optional<UserAccount> queryUser(String sql, Object... args) {
        java.util.List<UserAccount> users = jdbcTemplate.query(sql, userRowMapper, args);
        return users.stream().findFirst();
    }

    private Optional<UserQuota> queryQuota(Long userId) {
        java.util.List<UserQuota> quotas = jdbcTemplate.query("""
                SELECT user_id, total_quota, used_quota, remaining_quota, membership_remaining_quota
                FROM user_quota
                WHERE user_id = ?
                LIMIT 1
                """, quotaRowMapper, userId);
        return quotas.stream().findFirst();
    }

    private static Timestamp toTimestamp(OffsetDateTime dateTime) {
        return dateTime == null ? null : Timestamp.from(dateTime.toInstant());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String cleanMembershipStatus(String value) {
        return value == null || value.isBlank() ? "会员" : value.trim();
    }
}
