package com.yunxi.one.invitation;

import com.yunxi.one.auth.AuthStore;
import com.yunxi.one.auth.domain.UserAccount;
import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import com.yunxi.one.common.api.BusinessException;
import com.yunxi.one.common.security.UserRole;
import com.yunxi.one.invitation.domain.InvitationRecord;
import com.yunxi.one.invitation.dto.InvitationRecordView;
import com.yunxi.one.invitation.dto.InvitationSummaryView;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.yunxi.one.common.util.DateTimeUtils.toOffsetDateTime;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.math.BigInteger;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;

@Service
public class InvitationService {

    private static final Logger log = LoggerFactory.getLogger(InvitationService.class);
    private static final String INVITE_MEMBERSHIP_PACKAGE = "邀请奖励会员";
    private static final long INVITE_CODE_SPACE = 26L * 26 * 26 * 26 * 26;
    private static final long INVITE_CODE_MULTIPLIER = 7919L;
    private static final long INVITE_CODE_OFFSET = 104729L;
    private static final long INVITE_CODE_INVERSE = BigInteger.valueOf(INVITE_CODE_MULTIPLIER)
            .modInverse(BigInteger.valueOf(INVITE_CODE_SPACE))
            .longValue();

    private final AuthStore authStore;
    private final AdminPlatformConfigService platformConfigService;
    private final JdbcTemplate jdbcTemplate;
    private final RowMapper<InvitationRecord> recordRowMapper = (rs, rowNum) -> new InvitationRecord(
            rs.getLong("id"), rs.getLong("inviter_user_id"), rs.getLong("invitee_user_id"),
            rs.getInt("inviter_reward_quota"), rs.getInt("invitee_reward_quota"),
            toOffsetDateTime(rs.getTimestamp("created_at")));

    public InvitationService(AuthStore authStore,
                             AdminPlatformConfigService platformConfigService, JdbcTemplate jdbcTemplate) {
        this.authStore = authStore;
        this.platformConfigService = platformConfigService;
        this.jdbcTemplate = jdbcTemplate;
    }

    public InvitationSummaryView getSummary(Long userId) {
        UserAccount user = requireUser(userId);
        List<InvitationRecord> records = listInviterRecords(user.getId());
        InvitationRecord boundRecord = findByInvitee(user.getId());
        String boundInviterName = null;
        if (boundRecord != null) {
            boundInviterName = authStore.findUserById(boundRecord.getInviterUserId())
                    .map(u -> maskPhone(u.getPhone()))
                    .orElse("邀请人");
        }
        int threshold = getInviteRewardThreshold();
        int rewardDays = getInviteRewardDays();
        boolean rewardEnabled = isInviteRewardEnabled();
        int validDays = getInviteCodeValidDays();
        boolean inviteExpired = boundRecord == null && isInviteCodeExpired(user, validDays);
        String defaultHint = inviteExpired
                ? "邀请码填写已过有效期"
                : "填写邀请码仅在注册" + validDays + "天内有效";
        String inviteBindHint = platformConfigService.findConfigValue("membership", "inviteBindHint")
                .filter(v -> !v.isBlank())
                .orElse(defaultHint);
        return new InvitationSummaryView(createInviteCode(user.getId()), "/invite?inviteCode=" + createInviteCode(user.getId()),
                records.size(), boundRecord != null, boundInviterName, inviteBindHint, inviteExpired,
                rewardEnabled, threshold, rewardDays);
    }

    @Transactional
    public InvitationSummaryView bindInviteCode(Long inviteeUserId, String inviteCode) {
        UserAccount invitee = requireUser(inviteeUserId);
        if (findByInvitee(invitee.getId()) != null) {
            throw new BusinessException(40051, "你已经绑定过邀请码");
        }
        int validDays = getInviteCodeValidDays();
        if (validDays > 0 && isInviteCodeExpired(invitee, validDays)) {
            throw new BusinessException(40055, "邀请码填写已过有效期");
        }
        Long inviterUserId = parseInviteCode(inviteCode);
        if (inviterUserId.equals(invitee.getId())) {
            throw new BusinessException(40052, "不能填写自己的邀请码");
        }
        UserAccount inviter = authStore.findUserById(inviterUserId)
                .filter(user -> user.getRole() == UserRole.USER)
                .orElseThrow(() -> new BusinessException(40451, "邀请码无效"));
        InvitationRecord record = insertRecord(inviter.getId(), invitee.getId());
        checkAndGrantInviteMembershipReward(inviter.getId());
        return getSummary(invitee.getId());
    }

    public List<InvitationRecordView> listRecords(Long userId) {
        requireUser(userId);
        return listInviterRecords(userId).stream()
                .sorted(Comparator.comparing(InvitationRecord::getId).reversed())
                .map(record -> new InvitationRecordView(record, authStore.findUserById(record.getInviteeUserId()).orElse(null)))
                .toList();
    }

    private UserAccount requireUser(Long userId) {
        return authStore.findUserById(userId)
                .filter(user -> user.getRole() == UserRole.USER)
                .orElseThrow(() -> new BusinessException(40402, "User not found"));
    }

    private InvitationRecord insertRecord(Long inviterUserId, Long inviteeUserId) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        OffsetDateTime now = OffsetDateTime.now();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO invitation_record(inviter_user_id, invitee_user_id, inviter_reward_quota,
                        invitee_reward_quota, created_at, updated_at, is_deleted)
                    VALUES (?, ?, 0, 0, ?, ?, 0)
                    """, Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1, inviterUserId);
            statement.setLong(2, inviteeUserId);
            statement.setTimestamp(3, toTimestamp(now));
            statement.setTimestamp(4, toTimestamp(now));
            return statement;
        }, keyHolder);
        return new InvitationRecord(keyHolder.getKey().longValue(), inviterUserId, inviteeUserId,
                0, 0, now);
    }

    private List<InvitationRecord> listInviterRecords(Long inviterUserId) {
        return jdbcTemplate.query("""
                SELECT id, inviter_user_id, invitee_user_id, inviter_reward_quota, invitee_reward_quota, created_at
                FROM invitation_record
                WHERE inviter_user_id = ? AND is_deleted = 0
                ORDER BY id DESC
                LIMIT 50
                """, recordRowMapper, inviterUserId);
    }

    public boolean hasBoundInviteCode(Long userId) {
        return findByInvitee(userId) != null;
    }

    private InvitationRecord findByInvitee(Long inviteeUserId) {
        List<InvitationRecord> records = jdbcTemplate.query("""
                SELECT id, inviter_user_id, invitee_user_id, inviter_reward_quota, invitee_reward_quota, created_at
                FROM invitation_record
                WHERE invitee_user_id = ? AND is_deleted = 0
                LIMIT 1
                """, recordRowMapper, inviteeUserId);
        return records.stream().findFirst().orElse(null);
    }

    private String createInviteCode(Long userId) {
        long encoded = Math.floorMod(userId * INVITE_CODE_MULTIPLIER + INVITE_CODE_OFFSET, INVITE_CODE_SPACE);
        char[] chars = new char[5];
        for (int i = chars.length - 1; i >= 0; i--) {
            chars[i] = (char) ('A' + (encoded % 26));
            encoded = encoded / 26;
        }
        return new String(chars);
    }

    private Long parseInviteCode(String inviteCode) {
        String value = inviteCode == null ? "" : inviteCode.trim().toUpperCase();
        if (value.matches("[A-Z]{5}")) {
            long encoded = 0;
            for (int i = 0; i < value.length(); i++) {
                encoded = encoded * 26 + (value.charAt(i) - 'A');
            }
            return Math.floorMod((encoded - INVITE_CODE_OFFSET) * INVITE_CODE_INVERSE, INVITE_CODE_SPACE);
        }
        if (!value.startsWith("YX") || value.length() <= 2) {
            throw new BusinessException(40451, "邀请码无效");
        }
        try {
            return Long.parseLong(value.substring(2), 36);
        } catch (NumberFormatException ex) {
            throw new BusinessException(40451, "邀请码无效");
        }
    }

    private static Timestamp toTimestamp(OffsetDateTime dateTime) {
        return dateTime == null ? null : Timestamp.from(dateTime.toInstant());
    }

    // ---- 邀请奖励会员时长逻辑 ----

    private void checkAndGrantInviteMembershipReward(Long inviterUserId) {
        if (!isInviteRewardEnabled()) return;
        int threshold = getInviteRewardThreshold();
        if (threshold <= 0) return;
        int rewardDays = getInviteRewardDays();
        if (rewardDays <= 0) return;

        List<InvitationRecord> records = listInviterRecords(inviterUserId);
        int invitedCount = records.size();
        int rewardCyclesEarned = invitedCount / threshold;
        int rewardCyclesGranted = countInviteMembershipRewards(inviterUserId);

        if (rewardCyclesEarned > rewardCyclesGranted) {
            grantInviteMembershipReward(inviterUserId, rewardDays);
            log.info("Invite membership reward granted userId={}, invitedCount={}, cyclesEarned={}, granted={}, days={}",
                    inviterUserId, invitedCount, rewardCyclesEarned, rewardCyclesGranted + 1, rewardDays);
        }
    }

    private void grantInviteMembershipReward(Long userId, int rewardDays) {
        OffsetDateTime now = OffsetDateTime.now();
        // 查询用户当前最新的有效会员订单
        Timestamp latestExpire = jdbcTemplate.query("""
                SELECT expire_time FROM user_order
                WHERE user_id = ? AND pay_status = 'PAID' AND is_deleted = 0
                  AND (expire_time IS NULL OR expire_time > NOW(3))
                ORDER BY expire_time IS NULL DESC, expire_time DESC, id DESC
                LIMIT 1
                """, (rs, rowNum) -> rs.getTimestamp("expire_time"), userId)
                .stream().findFirst().orElse(null);

        OffsetDateTime newExpire;
        if (latestExpire == null) {
            // 最新订单是永久会员，不再叠加
            List<Timestamp> permanentCheck = jdbcTemplate.query("""
                    SELECT expire_time FROM user_order
                    WHERE user_id = ? AND pay_status = 'PAID' AND is_deleted = 0 AND expire_time IS NULL
                    LIMIT 1
                    """, (rs, rowNum) -> rs.getTimestamp("expire_time"), userId);
            if (!permanentCheck.isEmpty()) {
                log.info("User {} already has permanent membership, skip stacking", userId);
                return;
            }
            // 无有效会员，从现在开始
            newExpire = now.plusDays(rewardDays);
        } else {
            // 从当前会员到期时间顺延
            OffsetDateTime currentExpire = latestExpire.toInstant().atZone(ZoneId.systemDefault()).toOffsetDateTime();
            newExpire = currentExpire.plusDays(rewardDays);
            // 将现有有效订单标记为已处理（延长其到期时间）
            jdbcTemplate.update("""
                    UPDATE user_order
                    SET expire_time = ?, update_time = ?
                    WHERE user_id = ? AND pay_status = 'PAID' AND is_deleted = 0
                      AND expire_time = ?
                    """, toTimestamp(newExpire), toTimestamp(now), userId, latestExpire);
        }

        // 插入邀请奖励会员订单记录
        jdbcTemplate.update("""
                INSERT INTO user_order(user_id, package_type, amount, expire_time, remaining_quota,
                    pay_status, create_time, update_time, is_deleted)
                VALUES (?, ?, 0, ?, 0, 'PAID', ?, ?, 0)
                """, userId, INVITE_MEMBERSHIP_PACKAGE, toTimestamp(newExpire),
                toTimestamp(now), toTimestamp(now));
    }

    private int countInviteMembershipRewards(Long userId) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_order WHERE user_id = ? AND package_type = ? AND pay_status = 'PAID' AND is_deleted = 0",
                Long.class, userId, INVITE_MEMBERSHIP_PACKAGE);
        return count == null ? 0 : count.intValue();
    }

    private boolean isInviteRewardEnabled() {
        return platformConfigService.getBooleanConfig("membership", "inviteRewardEnabled", true);
    }

    private int getInviteRewardThreshold() {
        return platformConfigService.getIntConfig("membership", "inviteRewardThreshold", 5);
    }

    private int getInviteRewardDays() {
        return platformConfigService.getIntConfig("membership", "inviteRewardDays", 30);
    }

    private int getInviteCodeValidDays() {
        return platformConfigService.getIntConfig("membership", "inviteCodeValidDays", 3);
    }

    private boolean isInviteCodeExpired(UserAccount invitee, int validDays) {
        if (validDays <= 0) {
            return false;
        }
        OffsetDateTime createdAt = invitee.getCreatedAt();
        if (createdAt == null) {
            return false;
        }
        return OffsetDateTime.now().isAfter(createdAt.plusDays(validDays));
    }

    private static String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return "邀请人";
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
}
