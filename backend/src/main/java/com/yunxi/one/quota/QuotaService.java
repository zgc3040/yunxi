package com.yunxi.one.quota;

import com.yunxi.one.auth.AuthStore;
import com.yunxi.one.auth.AuthProperties;
import com.yunxi.one.auth.domain.UserAccount;
import com.yunxi.one.auth.domain.UserQuota;
import com.yunxi.one.auth.dto.QuotaView;
import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import com.yunxi.one.common.api.BusinessException;
import com.yunxi.one.common.model.PageQuery;
import com.yunxi.one.common.model.PageResult;
import com.yunxi.one.common.security.UserRole;
import static com.yunxi.one.common.util.StringUtils.cleanOrNull;
import com.yunxi.one.quota.domain.QuotaAdjustLog;
import com.yunxi.one.quota.domain.QuotaDeductLog;
import com.yunxi.one.quota.dto.AdminUserQuotaView;
import com.yunxi.one.quota.dto.QuotaAdjustLogView;
import com.yunxi.one.quota.dto.QuotaDeductLogView;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.yunxi.one.common.util.DateTimeUtils.toOffsetDateTime;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Service
public class QuotaService {

    private final AuthStore authStore;
    private final AuthProperties authProperties;
    private final AdminPlatformConfigService platformConfigService;
    private final MembershipService membershipService;
    private final JdbcTemplate jdbcTemplate;
    private final RowMapper<QuotaAdjustLog> adjustLogRowMapper = (rs, rowNum) -> new QuotaAdjustLog(
            rs.getLong("id"), rs.getLong("user_id"), rs.getLong("operator_id"), rs.getInt("delta"),
            rs.getInt("before_quota"), rs.getInt("after_quota"), rs.getString("reason"),
            toOffsetDateTime(rs.getTimestamp("created_at")));
    private final RowMapper<QuotaDeductLog> deductLogRowMapper = (rs, rowNum) -> new QuotaDeductLog(
            rs.getLong("id"), rs.getString("event_id"), rs.getLong("user_id"), rs.getString("wechat_openid"),
            rs.getLong("role_id"), rs.getInt("deduct_count"), rs.getObject("before_quota", Integer.class),
            rs.getObject("after_quota", Integer.class), rs.getString("status"), rs.getString("fail_reason"),
            toOffsetDateTime(rs.getTimestamp("created_at")));

    public QuotaService(AuthStore authStore, AuthProperties authProperties,
                        AdminPlatformConfigService platformConfigService, MembershipService membershipService,
                        JdbcTemplate jdbcTemplate) {
        this.authStore = authStore;
        this.authProperties = authProperties;
        this.platformConfigService = platformConfigService;
        this.membershipService = membershipService;
        this.jdbcTemplate = jdbcTemplate;
    }

    public QuotaView getUserQuota(Long userId) {
        UserQuota quota = requireCurrentQuota(userId);
        MembershipService.MembershipInfo membership = membershipService.findMembershipInfo(userId);
        return QuotaView.from(quota, membership.status(), membership.expireAt());
    }

    public PageResult<AdminUserQuotaView> listUserQuotas(PageQuery query, String keyword) {
        List<UserAccount> users = authStore.listUsers().stream()
                .filter(user -> user.getRole() == UserRole.USER)
                .filter(user -> {
                    if (keyword == null || keyword.isBlank()) return true;
                    String kw = keyword.trim().toLowerCase();
                    return (user.getPhone() != null && user.getPhone().contains(kw))
                            || (user.getNickname() != null && user.getNickname().toLowerCase().contains(kw));
                })
                .toList();
        int fromIndex = Math.min(query.offset(), users.size());
        int toIndex = Math.min(fromIndex + query.getPageSize(), users.size());
        List<AdminUserQuotaView> views = users.subList(fromIndex, toIndex).stream()
                .map(user -> {
                    MembershipService.MembershipInfo membership = membershipService.findMembershipInfo(user.getId());
                    return new AdminUserQuotaView(user, requireCurrentQuota(user.getId()),
                            membership.status(), membership.expireAt(), membership.planId(), true);
                })
                .toList();
        return PageResult.of(views, users.size(), query);
    }

    public AdminUserQuotaView getAdminUser(Long userId) {
        UserAccount user = authStore.findUserById(userId)
                .filter(item -> item.getRole() == UserRole.USER)
                .orElseThrow(() -> new BusinessException(40402, "用户未找到"));
        MembershipService.MembershipInfo membership = membershipService.findMembershipInfo(userId);
        return new AdminUserQuotaView(user, requireCurrentQuota(userId), membership.status(), membership.expireAt(), membership.planId());
    }

    @Transactional
    public AdminUserQuotaView adjustQuota(Long userId, int delta, String reason, Long operatorId) {
        if (delta == 0) {
            throw new BusinessException(40031, "调整 token 额度不能为 0");
        }
        UserAccount user = authStore.findUserById(userId)
                .filter(item -> item.getRole() == UserRole.USER)
                .orElseThrow(() -> new BusinessException(40402, "用户未找到"));
        UserQuota before = requireCurrentQuota(userId);
        int nextRemaining = before.getRemainingQuota() + delta;
        if (nextRemaining < 0) {
            throw new BusinessException(40032, "剩余 token 额度不能小于 0");
        }
        UserQuota after = authStore.replaceQuota(userId,
                new UserQuota(userId, before.getUsedQuota() + nextRemaining, before.getUsedQuota(), nextRemaining));
        QuotaAdjustLog log = createAdjustLog(userId, operatorId, delta, before.getRemainingQuota(),
                after.getRemainingQuota(), cleanOrNull(reason), OffsetDateTime.now());
        insertAdjustLog(log);
        return new AdminUserQuotaView(user, after);
    }

    @Transactional
    public AdminUserQuotaView clearQuota(Long userId, Long operatorId) {
        UserAccount user = authStore.findUserById(userId)
                .filter(item -> item.getRole() == UserRole.USER)
                .orElseThrow(() -> new BusinessException(40402, "用户未找到"));
        UserQuota before = requireCurrentQuota(userId);
        if (before.getRemainingQuota() <= 0) {
            return new AdminUserQuotaView(user, before);
        }
        UserQuota after = authStore.replaceQuota(userId,
                new UserQuota(userId, 0, before.getUsedQuota(), 0));
        QuotaAdjustLog log = createAdjustLog(userId, operatorId, -before.getRemainingQuota(),
                before.getRemainingQuota(), 0, "管理员清空剩余 Token 额度", OffsetDateTime.now());
        insertAdjustLog(log);
        return new AdminUserQuotaView(user, after);
    }

    @Transactional
    public AdminUserQuotaView updateUser(Long userId, String phone, String nickname, int status,
                                         Boolean membershipEnabled, Long membershipPlanId,
                                         String membershipExpireAt) {
        if (status != 0 && status != 1) {
            throw new BusinessException(40034, "用户状态不正确");
        }
        UserAccount user = authStore.findUserById(userId)
                .filter(item -> item.getRole() == UserRole.USER)
                .orElseThrow(() -> new BusinessException(40402, "用户未找到"));
        String cleanPhone = cleanOrNull(phone);
        if (cleanPhone == null) {
            throw new BusinessException(40035, "手机号不能为空");
        }
        authStore.findUserByPhone(cleanPhone)
                .filter(existing -> !existing.getId().equals(user.getId()))
                .ifPresent(existing -> {
                    throw new BusinessException(40036, "手机号已被其他用户使用");
                });
        String cleanNickname = cleanOrNull(nickname);
        UserAccount after = authStore.updateUserProfile(userId, cleanPhone, cleanNickname, status, OffsetDateTime.now());
        if (membershipEnabled != null) {
            membershipService.updateMembership(userId, membershipEnabled, membershipPlanId, membershipExpireAt);
            // 选择套餐时，将套餐额度同步到 user_quota
            if (membershipEnabled && membershipPlanId != null) {
                long planQuota = membershipService.findPlanQuotaTokens(membershipPlanId);
                if (planQuota > 0) {
                    authStore.replaceQuota(userId, new UserQuota(userId,
                            (int) planQuota, 0, (int) planQuota));
                }
            }
        }
        MembershipService.MembershipInfo membership = membershipService.findMembershipInfo(userId);
        return new AdminUserQuotaView(after, requireCurrentQuota(userId), membership.status(), membership.expireAt(), membership.planId());
    }

    @Transactional
    public QuotaView rechargeQuota(Long userId, int tokenQuota, String reason) {
        if (tokenQuota <= 0) {
            throw new BusinessException(40033, "充值额度必须为正数");
        }
        UserAccount user = authStore.findUserById(userId)
                .filter(item -> item.getRole() == UserRole.USER)
                .orElseThrow(() -> new BusinessException(40402, "用户未找到"));
        UserQuota before = requireCurrentQuota(user.getId());
        UserQuota after = authStore.replaceQuota(user.getId(),
                new UserQuota(user.getId(), before.getTotalQuota() + tokenQuota, before.getUsedQuota(),
                        before.getRemainingQuota() + tokenQuota));
        QuotaAdjustLog log = createAdjustLog(user.getId(), null, tokenQuota, before.getRemainingQuota(),
                after.getRemainingQuota(), cleanOrNull(reason), OffsetDateTime.now());
        insertAdjustLog(log);
        return QuotaView.from(after);
    }

    public PageResult<QuotaAdjustLogView> listAdjustLogs(PageQuery query) {
        return listAdjustLogs(query, null, null, null, null);
    }

    public PageResult<QuotaAdjustLogView> listAdjustLogs(PageQuery query, Long userId,
                                                          String startDate, String endDate, String keyword) {
        // Build WHERE clauses
        StringBuilder where = new StringBuilder(" WHERE 1=1");
        java.util.List<Object> countParams = new java.util.ArrayList<>();
        java.util.List<Object> queryParams = new java.util.ArrayList<>();

        if (userId != null) {
            where.append(" AND a.user_id = ?");
            countParams.add(userId);
            queryParams.add(userId);
        }
        if (startDate != null && !startDate.isBlank()) {
            where.append(" AND a.created_at >= ?");
            countParams.add(startDate + " 00:00:00");
            queryParams.add(startDate + " 00:00:00");
        }
        if (endDate != null && !endDate.isBlank()) {
            where.append(" AND a.created_at <= ?");
            countParams.add(endDate + " 23:59:59");
            queryParams.add(endDate + " 23:59:59");
        }
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND (u.phone LIKE ? OR u.nickname LIKE ? OR a.reason LIKE ?)");
            String like = "%" + keyword + "%";
            countParams.add(like);
            countParams.add(like);
            countParams.add(like);
            queryParams.add(like);
            queryParams.add(like);
            queryParams.add(like);
        }

        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM quota_adjust_log a LEFT JOIN sys_user u ON a.user_id = u.id" + where,
                Long.class, countParams.toArray());

        queryParams.add(query.getPageSize());
        queryParams.add(query.offset());

        List<QuotaAdjustLogView> logs = jdbcTemplate.query("""
                        SELECT a.*, u.phone AS user_phone, u.nickname AS user_nickname,
                               op.phone AS operator_phone
                        FROM quota_adjust_log a
                        LEFT JOIN sys_user u ON a.user_id = u.id
                        LEFT JOIN sys_user op ON a.operator_id = op.id
                        """ + where + " ORDER BY a.id DESC LIMIT ? OFFSET ?",
                (rs, rowNum) -> {
                    QuotaAdjustLog log = new QuotaAdjustLog(
                            rs.getLong("id"), rs.getLong("user_id"), rs.getLong("operator_id"),
                            rs.getInt("delta"), rs.getInt("before_quota"), rs.getInt("after_quota"),
                            rs.getString("reason"), toOffsetDateTime(rs.getTimestamp("created_at")));
                    QuotaAdjustLogView view = new QuotaAdjustLogView(log);
                    view.setUserPhone(rs.getString("user_phone"));
                    view.setUserNickname(rs.getString("user_nickname"));
                    view.setOperatorPhone(rs.getString("operator_phone"));
                    return view;
                }, queryParams.toArray());

        return PageResult.of(logs, total == null ? 0 : total, query);
    }

    public Map<String, Object> getAdjustLogStats() {
        Map<String, Object> stats = new java.util.LinkedHashMap<>();
        stats.put("todayCount", jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM quota_adjust_log WHERE created_at >= CURDATE()", Long.class));
        stats.put("todayDelta", jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(delta), 0) FROM quota_adjust_log WHERE created_at >= CURDATE()", Long.class));
        stats.put("totalCount", jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM quota_adjust_log", Long.class));
        stats.put("totalDelta", jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(delta), 0) FROM quota_adjust_log", Long.class));
        return stats;
    }

    @Transactional
    public QuotaView grantMembershipQuota(Long userId, int tokenQuota, OffsetDateTime expireAt, String reason) {
        if (tokenQuota <= 0) {
            throw new BusinessException(40033, "会员额度必须为正数");
        }
        UserQuota before = requireCurrentQuota(userId);
        jdbcTemplate.update("""
                UPDATE user_quota
                SET total_quota = total_quota + ?,
                    remaining_quota = remaining_quota + ?,
                    membership_remaining_quota = membership_remaining_quota + ?,
                    version = version + 1
                WHERE user_id = ?
                """, tokenQuota, tokenQuota, tokenQuota, userId);
        UserQuota after = requireQuota(userId);
        insertAdjustLog(createAdjustLog(userId, null, tokenQuota, before.getRemainingQuota(),
                after.getRemainingQuota(), cleanOrNull(reason), OffsetDateTime.now()));
        MembershipService.MembershipInfo membership = membershipService.findMembershipInfo(userId);
        return QuotaView.from(after, membership.status(), membership.expireAt());
    }

    @Transactional
    public synchronized QuotaDeductLog deductConversationQuota(String eventId, Long userId, String wechatOpenid,
                                                               Long roleId, int deductCount) {
        QuotaDeductLog existing = findDeductLog(eventId);
        if (existing != null) {
            return existing;
        }
        UserQuota before = requireCurrentQuota(userId);
        if (deductCount <= 0) {
            QuotaDeductLog log = createDeductLog(eventId, userId, wechatOpenid, roleId, deductCount,
                    before.getRemainingQuota(), before.getRemainingQuota(), "FAILED", "Invalid deduct count");
            return log;
        }
        int actualDeductCount = Math.min(deductCount, before.getRemainingQuota());
        UserQuota after = authStore.deductQuota(userId, actualDeductCount).orElse(null);
        if (after == null) {
            QuotaDeductLog log = createDeductLog(eventId, userId, wechatOpenid, roleId, actualDeductCount,
                    before.getRemainingQuota(), before.getRemainingQuota(), "FAILED", "Insufficient quota");
            return log;
        }
        QuotaDeductLog log = createDeductLog(eventId, userId, wechatOpenid, roleId, actualDeductCount,
                before.getRemainingQuota(), after.getRemainingQuota(), "SUCCESS", null);
        return log;
    }

    public synchronized QuotaDeductLog findDeductLog(String eventId) {
        List<QuotaDeductLog> logs = jdbcTemplate.query("""
                SELECT * FROM quota_deduct_log
                WHERE event_id = ?
                LIMIT 1
                """, deductLogRowMapper, eventId);
        return logs.stream().findFirst().orElse(null);
    }

    public PageResult<QuotaDeductLogView> listDeductLogs(PageQuery query) {
        return listDeductLogs(query, null, null, null, null, null);
    }

    public PageResult<QuotaDeductLogView> listDeductLogs(PageQuery query, Long userId,
                                                          String startDate, String endDate,
                                                          String keyword, String status) {
        StringBuilder where = new StringBuilder(" WHERE 1=1");
        java.util.List<Object> countParams = new java.util.ArrayList<>();
        java.util.List<Object> queryParams = new java.util.ArrayList<>();

        if (userId != null) {
            where.append(" AND d.user_id = ?");
            countParams.add(userId);
            queryParams.add(userId);
        }
        if (startDate != null && !startDate.isBlank()) {
            where.append(" AND d.created_at >= ?");
            countParams.add(startDate + " 00:00:00");
            queryParams.add(startDate + " 00:00:00");
        }
        if (endDate != null && !endDate.isBlank()) {
            where.append(" AND d.created_at <= ?");
            countParams.add(endDate + " 23:59:59");
            queryParams.add(endDate + " 23:59:59");
        }
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND (d.wechat_openid LIKE ? OR d.fail_reason LIKE ?)");
            String like = "%" + keyword + "%";
            countParams.add(like);
            countParams.add(like);
            queryParams.add(like);
            queryParams.add(like);
        }
        if (status != null && !status.isBlank()) {
            where.append(" AND d.status = ?");
            countParams.add(status);
            queryParams.add(status);
        }

        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM quota_deduct_log d" + where,
                Long.class, countParams.toArray());

        queryParams.add(query.getPageSize());
        queryParams.add(query.offset());

        List<QuotaDeductLogView> logs = jdbcTemplate.query("""
                        SELECT d.*, u.phone AS user_phone
                        FROM quota_deduct_log d
                        LEFT JOIN sys_user u ON d.user_id = u.id
                        """ + where + " ORDER BY d.id DESC LIMIT ? OFFSET ?",
                (rs, rowNum) -> {
                    QuotaDeductLog log = new QuotaDeductLog(
                            rs.getLong("id"), rs.getString("event_id"), rs.getLong("user_id"),
                            rs.getString("wechat_openid"), rs.getLong("role_id"), rs.getInt("deduct_count"),
                            rs.getObject("before_quota", Integer.class), rs.getObject("after_quota", Integer.class),
                            rs.getString("status"), rs.getString("fail_reason"),
                            toOffsetDateTime(rs.getTimestamp("created_at")));
                    QuotaDeductLogView view = new QuotaDeductLogView(log);
                    view.setUserPhone(rs.getString("user_phone"));
                    return view;
                }, queryParams.toArray());

        return PageResult.of(logs, total == null ? 0 : total, query);
    }

    public Map<String, Object> getDeductLogStats() {
        Map<String, Object> stats = new java.util.LinkedHashMap<>();
        stats.put("todayCount", jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM quota_deduct_log WHERE created_at >= CURDATE()", Long.class));
        stats.put("todayDeductTotal", jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(deduct_count), 0) FROM quota_deduct_log WHERE created_at >= CURDATE()", Long.class));
        stats.put("totalCount", jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM quota_deduct_log", Long.class));
        stats.put("totalDeductTotal", jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(deduct_count), 0) FROM quota_deduct_log", Long.class));
        stats.put("todayFailCount", jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM quota_deduct_log WHERE created_at >= CURDATE() AND status = 'FAILED'", Long.class));
        return stats;
    }

    public PageResult<QuotaDeductLogView> listUserDeductLogs(Long userId, PageQuery query) {
        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM quota_deduct_log WHERE user_id = ?", Long.class, userId);
        List<QuotaDeductLogView> logs = jdbcTemplate.query("""
                        SELECT * FROM quota_deduct_log
                        WHERE user_id = ?
                        ORDER BY id DESC
                        LIMIT ? OFFSET ?
                        """, deductLogRowMapper, userId, query.getPageSize(), query.offset())
                .stream()
                .map(QuotaDeductLogView::new)
                .toList();
        return PageResult.of(logs, total == null ? 0 : total, query);
    }

    public int deleteAdjustLogs(List<Long> ids) {
        if (ids == null || ids.isEmpty()) return 0;
        String placeholders = ids.stream().map(id -> "?").reduce((a, b) -> a + "," + b).orElse("");
        return jdbcTemplate.update("DELETE FROM quota_adjust_log WHERE id IN (" + placeholders + ")", ids.toArray());
    }

    public int deleteDeductLogs(List<Long> ids) {
        if (ids == null || ids.isEmpty()) return 0;
        String placeholders = ids.stream().map(id -> "?").reduce((a, b) -> a + "," + b).orElse("");
        return jdbcTemplate.update("DELETE FROM quota_deduct_log WHERE id IN (" + placeholders + ")", ids.toArray());
    }

    private QuotaDeductLog createDeductLog(String eventId, Long userId, String wechatOpenid, Long roleId,
                                           int deductCount, Integer beforeQuota, Integer afterQuota, String status,
                                           String failReason) {
        QuotaDeductLog log = new QuotaDeductLog(0L, eventId, userId, wechatOpenid, roleId,
                deductCount, beforeQuota, afterQuota, status, failReason, OffsetDateTime.now());
        return insertDeductLog(log);
    }

    private QuotaAdjustLog createAdjustLog(Long userId, Long operatorId, int delta, int beforeQuota, int afterQuota,
                                           String reason, OffsetDateTime createdAt) {
        return new QuotaAdjustLog(0L, userId, operatorId,
                delta, beforeQuota, afterQuota, reason, createdAt);
    }

    private QuotaAdjustLog insertAdjustLog(QuotaAdjustLog log) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO quota_adjust_log(user_id, operator_id, delta, before_quota, after_quota, reason, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1, log.getUserId());
            statement.setLong(2, log.getOperatorId() == null ? 0L : log.getOperatorId());
            statement.setInt(3, log.getDelta());
            statement.setInt(4, log.getBeforeQuota());
            statement.setInt(5, log.getAfterQuota());
            statement.setString(6, log.getReason());
            statement.setTimestamp(7, toTimestamp(log.getCreatedAt()));
            return statement;
        }, keyHolder);
        return new QuotaAdjustLog(keyHolder.getKey().longValue(), log.getUserId(), log.getOperatorId(),
                log.getDelta(), log.getBeforeQuota(), log.getAfterQuota(), log.getReason(), log.getCreatedAt());
    }

    private QuotaDeductLog insertDeductLog(QuotaDeductLog log) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO quota_deduct_log(event_id, user_id, wechat_openid, role_id, deduct_count,
                        before_quota, after_quota, status, fail_reason, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, log.getEventId());
            statement.setLong(2, log.getUserId());
            statement.setString(3, log.getWechatOpenid());
            statement.setLong(4, log.getRoleId());
            statement.setInt(5, log.getDeductCount());
            statement.setObject(6, log.getBeforeQuota());
            statement.setObject(7, log.getAfterQuota());
            statement.setString(8, log.getStatus());
            statement.setString(9, log.getFailReason());
            statement.setTimestamp(10, toTimestamp(log.getCreatedAt()));
            return statement;
        }, keyHolder);
        return new QuotaDeductLog(keyHolder.getKey().longValue(), log.getEventId(), log.getUserId(),
                log.getWechatOpenid(), log.getRoleId(), log.getDeductCount(), log.getBeforeQuota(),
                log.getAfterQuota(), log.getStatus(), log.getFailReason(), log.getCreatedAt());
    }

    public String getUserAllowedFeatures(Long userId) {
        return membershipService.getUserAllowedFeatures(userId);
    }

    /**
     * Check if a user is allowed to use a specific feature.
     * @param userId the user ID
     * @param feature the feature name (e.g., "image", "voice", "video")
     * @return true if the user is allowed to use the feature
     */
    public boolean isFeatureAllowed(Long userId, String feature) {
        return membershipService.isFeatureAllowed(userId, feature);
    }

    private static Timestamp toTimestamp(OffsetDateTime dateTime) {
        return dateTime == null ? null : Timestamp.from(dateTime.toInstant());
    }

    public int countActiveMembers() {
        return membershipService.countActiveMembers();
    }

    public int countNewUsersToday() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_user WHERE DATE(created_at) = CURDATE()",
                Integer.class);
        return count == null ? 0 : count;
    }

    private UserQuota requireQuota(Long userId) {
        return authStore.ensureQuota(userId, defaultTrialTokenQuota());
    }

    private UserQuota requireCurrentQuota(Long userId) {
        requireQuota(userId);
        reconcileExpiredMembershipQuota(userId);
        return requireQuota(userId);
    }

    private void reconcileExpiredMembershipQuota(Long userId) {
        boolean hasActiveMembership = !jdbcTemplate.query("""
                SELECT 1 FROM user_order
                WHERE user_id = ? AND pay_status = 'PAID' AND is_deleted = 0
                  AND (expire_time IS NULL OR expire_time > NOW(3))
                LIMIT 1
                """, (rs, rowNum) -> 1, userId).isEmpty();
        if (hasActiveMembership) {
            return;
        }
        jdbcTemplate.update("""
                UPDATE user_quota
                SET total_quota = GREATEST(used_quota,
                        total_quota - LEAST(membership_remaining_quota, remaining_quota)),
                    remaining_quota = GREATEST(0, remaining_quota - membership_remaining_quota),
                    membership_remaining_quota = 0,
                    version = version + 1
                WHERE user_id = ?
                  AND membership_remaining_quota > 0
                """, userId);
    }

    private int defaultTrialTokenQuota() {
        return Math.max(0, platformConfigService.getIntConfig("membership", "freeTrialQuota",
                authProperties.getQuota().getDefaultTotal()));
    }

}
