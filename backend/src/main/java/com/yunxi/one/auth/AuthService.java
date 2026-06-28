package com.yunxi.one.auth;

import com.yunxi.one.auth.domain.AuthSession;
import com.yunxi.one.auth.domain.SmsCodeEntry;
import com.yunxi.one.auth.domain.UserAccount;
import com.yunxi.one.auth.domain.UserQuota;
import com.yunxi.one.auth.dto.AdminLoginResponse;
import com.yunxi.one.auth.dto.LoginResponse;
import com.yunxi.one.auth.dto.QuotaView;
import com.yunxi.one.auth.dto.SendSmsCodeResponse;
import com.yunxi.one.auth.dto.UserView;
import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import com.yunxi.one.common.api.BusinessException;
import com.yunxi.one.common.security.RateLimitService;
import static com.yunxi.one.common.util.StringUtils.cleanOrNull;
import com.yunxi.one.invitation.InvitationService;
import com.yunxi.one.platform.MailService;
import com.yunxi.one.sms.SmsScene;
import com.yunxi.one.sms.SmsSendResult;
import com.yunxi.one.sms.SmsSender;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;

@Service
public class AuthService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String PROVIDER_MANAGED_CODE = "__ALI__";
    private static final java.util.Set<String> MOCK_CODE_WHITELIST = java.util.Set.of("19912916510");

    private final AuthProperties properties;
    private final AuthStore store;
    private final InvitationService invitationService;
    private final AdminPlatformConfigService platformConfigService;
    private final SmsSender smsSender;
    private final RateLimitService rateLimitService;
    private final MailService mailService;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final ConcurrentLinkedQueue<Long> recentRegistrations = new ConcurrentLinkedQueue<>();
    private static final int SPIKE_THRESHOLD = 20;
    private static final int SPIKE_WINDOW_MINUTES = 10;

    @Value("${app.admin-login.max-fail-attempts:5}")
    private int adminLoginMaxFailAttempts = 5;
    @Value("${app.admin-login.lock-minutes:15}")
    private int adminLoginLockMinutes = 15;

    public AuthService(AuthProperties properties, AuthStore store, InvitationService invitationService,
                       AdminPlatformConfigService platformConfigService, SmsSender smsSender,
                       RateLimitService rateLimitService, MailService mailService) {
        this.properties = properties;
        this.store = store;
        this.invitationService = invitationService;
        this.platformConfigService = platformConfigService;
        this.smsSender = smsSender;
        this.rateLimitService = rateLimitService;
        this.mailService = mailService;
        bootstrapAdminIfNeeded();
    }

    private void bootstrapAdminIfNeeded() {
        if (store.findAnyAdmin().isPresent()) {
            return;
        }
        String username = cleanOrNull(properties.getAuth().getAdminUsername());
        String password = cleanOrNull(properties.getAuth().getAdminPassword());
        if (username == null || password == null || password.length() < 12) {
            throw new IllegalStateException(
                    "No administrator exists. Set ADMIN_USERNAME and an ADMIN_PASSWORD of at least 12 characters.");
        }
        store.ensureAdminUser(username, passwordEncoder.encode(password), OffsetDateTime.now());
    }

    public SendSmsCodeResponse sendSmsCode(String phone) {
        OffsetDateTime now = OffsetDateTime.now();
        int resendInterval = properties.getSms().getResendIntervalSeconds();

        Optional<OffsetDateTime> lastSentAt = store.findLastSmsSentAt(phone, SmsScene.LOGIN_REGISTER);
        if (lastSentAt.isPresent()) {
            long secondsSinceLastSend = Duration.between(lastSentAt.get(), now).getSeconds();
            if (secondsSinceLastSend < resendInterval) {
                throw new BusinessException(40013, "验证码发送过于频繁");
            }
        }

        int dailyCount = store.getDailySmsCount(phone, now.toLocalDate());
        if (dailyCount >= properties.getSms().getDailySendLimit()) {
            throw new BusinessException(40014, "今日验证码发送次数已达上限");
        }

        if (store.findUserByPhone(phone).map(user -> user.getStatus() == 0).orElse(false)) {
            throw new BusinessException(40080, "账号已封禁，请联系客服");
        }

        boolean mockProvider = smsSender.isMockProvider();
        String code = mockProvider ? createCode(phone) : PROVIDER_MANAGED_CODE;
        int expireSeconds = smsSender.codeExpireSeconds();
        SmsSendResult sendResult = smsSender.sendCode(phone, code, SmsScene.LOGIN_REGISTER);
        OffsetDateTime expiresAt = now.plusSeconds(expireSeconds);
        store.saveSmsCode(new SmsCodeEntry(phone, code, SmsScene.LOGIN_REGISTER, expiresAt), now);

        String debugCode = mockProvider ? sendResult.getDebugCode() : null;
        return new SendSmsCodeResponse(expireSeconds, resendInterval, debugCode);
    }

    @Transactional
    public LoginResponse login(String phone, String code, String inviteCode) {
        OffsetDateTime now = OffsetDateTime.now();
        SmsCodeEntry entry = store.findSmsCode(phone, SmsScene.LOGIN_REGISTER)
                .orElseThrow(() -> new BusinessException(40012, "验证码已过期"));

        if (entry.isExpired(now)) {
            store.deleteSmsCode(phone, SmsScene.LOGIN_REGISTER);
            throw new BusinessException(40012, "验证码已过期");
        }
        boolean verified = PROVIDER_MANAGED_CODE.equals(entry.getCode())
                ? smsSender.verifyCode(phone, code, SmsScene.LOGIN_REGISTER)
                : entry.getCode().equals(code);
        if (!verified) {
            throw new BusinessException(40011, "验证码不正确");
        }

        store.deleteSmsCode(phone, SmsScene.LOGIN_REGISTER);

        Optional<UserAccount> existingUser = store.findUserByPhone(phone);
        boolean newUser = existingUser.isEmpty();
        UserAccount user = existingUser.orElseGet(() ->
                store.createPhoneUser(phone, defaultTrialTokenQuota(), now));
        if (user.getStatus() == 0) {
            throw new BusinessException(40080, "账号已封禁，请联系客服");
        }
        store.updateLastLoginAt(user.getId(), now);

        // 用户激增检测
        if (newUser) {
            checkUserSpike();
        }

        UserQuota quota = store.ensureQuota(user.getId(), defaultTrialTokenQuota());
        String token = UUID.randomUUID().toString().replace("-", "");
        store.saveSession(new AuthSession(token, user.getId(),
                now.plusSeconds(properties.getAuth().getTokenExpireSeconds())));

        if (inviteCode != null && !inviteCode.isBlank() && !invitationService.hasBoundInviteCode(user.getId())) {
            try {
                invitationService.bindInviteCode(user.getId(), inviteCode);
            } catch (BusinessException ex) {
                if (ex.getCode() != 40051) {
                    throw ex;
                }
            }
            quota = store.ensureQuota(user.getId(), defaultTrialTokenQuota());
        }

        return new LoginResponse(token, newUser, toUserView(user), QuotaView.from(quota));
    }

    public AdminLoginResponse adminLogin(String username, String password) {
        OffsetDateTime now = OffsetDateTime.now();
        String lockKey = username.toLowerCase();
        String rateLimitKey = "admin-login:account:" + lockKey;
        if (rateLimitService.isBlocked(rateLimitKey, adminLoginMaxFailAttempts)) {
            throw new BusinessException(40015,
                    "登录失败次数过多，账号已锁定 " + adminLoginLockMinutes + " 分钟");
        }

        UserAccount user = store.findUserByUsername(username)
                .filter(UserAccount::isAdmin)
                .orElseThrow(() -> {
                    return recordFailedAttempt(rateLimitKey);
                });
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw recordFailedAttempt(rateLimitKey);
        }

        rateLimitService.clear(rateLimitKey);

        store.updateLastLoginAt(user.getId(), now);
        String token = UUID.randomUUID().toString().replace("-", "");
        store.saveSession(new AuthSession(token, user.getId(),
                now.plusSeconds(properties.getAuth().getTokenExpireSeconds())));
        return new AdminLoginResponse(token, UserView.from(user));
    }

    private BusinessException recordFailedAttempt(String key) {
        boolean allowed = rateLimitService.tryAcquire(key, adminLoginMaxFailAttempts,
                Duration.ofMinutes(adminLoginLockMinutes));
        return allowed
                ? new BusinessException(40011, "用户名或密码不正确")
                : new BusinessException(40015,
                "登录失败次数过多，账号已锁定 " + adminLoginLockMinutes + " 分钟");
    }

    @Transactional
    public UserView updateAdminAccountSecurity(String token, String username, String oldPassword,
                                               String newPassword, String confirmPassword) {
        UserAccount currentAdmin = resolveUserByToken(token);
        if (!currentAdmin.isAdmin()) {
            throw new BusinessException(40003, "无权限");
        }
        if (!passwordEncoder.matches(cleanRequired(oldPassword, "旧密码不能为空"), currentAdmin.getPasswordHash())) {
            throw new BusinessException(40011, "旧密码不正确");
        }

        String cleanUsername = cleanRequired(username, "管理员账号不能为空");
        store.findUserByUsername(cleanUsername)
                .filter(existing -> !existing.getId().equals(currentAdmin.getId()))
                .ifPresent(existing -> {
                    throw new BusinessException(40036, "管理员账号已存在");
                });

        String cleanNewPassword = cleanOrNull(newPassword);
        String passwordHash = null;
        if (cleanNewPassword != null) {
            if (cleanNewPassword.length() < 6 || cleanNewPassword.length() > 32) {
                throw new BusinessException(40037, "新密码长度需为 6-32 位");
            }
            if (!cleanNewPassword.equals(cleanOrNull(confirmPassword))) {
                throw new BusinessException(40038, "两次输入的新密码不一致");
            }
            passwordHash = passwordEncoder.encode(cleanNewPassword);
        }

        UserAccount updated = store.updateAdminCredentials(currentAdmin.getId(), cleanUsername, passwordHash,
                OffsetDateTime.now());
        store.deleteSessionsByUserId(currentAdmin.getId());
        return UserView.from(updated);
    }

    public UserView requireCurrentUser(String token) {
        UserAccount user = resolveUserByToken(token);
        return toUserView(user);
    }

    public UserView updateUserProfile(String token, String nickname) {
        UserAccount currentUser = resolveUserByToken(token);
        if (currentUser.isAdmin()) {
            throw new BusinessException(40003, "无权限");
        }

        String cleanNickname = cleanRequired(nickname, "昵称不能为空");
        if (cleanNickname.length() > 100) {
            throw new BusinessException(40000, "昵称不能超过 100 个字符");
        }

        UserAccount updated = store.updateUserProfile(currentUser.getId(), currentUser.getPhone(),
                cleanNickname, currentUser.getStatus(), OffsetDateTime.now());
        return toUserView(updated);
    }

    public UserView toggleYouthMode(String token, boolean enabled) {
        UserAccount currentUser = resolveUserByToken(token);
        if (currentUser.isAdmin()) {
            throw new BusinessException(40003, "无权限");
        }
        UserAccount updated = store.updateYouthMode(currentUser.getId(), enabled, OffsetDateTime.now());
        return toUserView(updated);
    }

    public UserView toggleStickerEnabled(String token, boolean enabled) {
        UserAccount currentUser = resolveUserByToken(token);
        UserAccount updated = store.updateStickerEnabled(currentUser.getId(), enabled, OffsetDateTime.now());
        return toUserView(updated);
    }

    public void logout(String token) {
        if (token != null && !token.isBlank()) {
            store.deleteSession(token);
        }
    }

    public SendSmsCodeResponse sendChangePhoneCode(String phone) {
        OffsetDateTime now = OffsetDateTime.now();
        int resendInterval = properties.getSms().getResendIntervalSeconds();

        Optional<OffsetDateTime> lastSentAt = store.findLastSmsSentAt(phone, SmsScene.BIND_NEW_PHONE);
        if (lastSentAt.isPresent()) {
            long secondsSinceLastSend = Duration.between(lastSentAt.get(), now).getSeconds();
            if (secondsSinceLastSend < resendInterval) {
                throw new BusinessException(40013, "验证码发送过于频繁");
            }
        }

        int dailyCount = store.getDailySmsCount(phone, now.toLocalDate());
        if (dailyCount >= properties.getSms().getDailySendLimit()) {
            throw new BusinessException(40014, "今日验证码发送次数已达上限");
        }

        boolean mockProvider = smsSender.isMockProvider();
        String code = mockProvider ? createCode(phone) : PROVIDER_MANAGED_CODE;
        int expireSeconds = smsSender.codeExpireSeconds();
        SmsSendResult sendResult = smsSender.sendCode(phone, code, SmsScene.BIND_NEW_PHONE);
        OffsetDateTime expiresAt = now.plusSeconds(expireSeconds);
        store.saveSmsCode(new SmsCodeEntry(phone, code, SmsScene.BIND_NEW_PHONE, expiresAt), now);

        String debugCode = mockProvider ? sendResult.getDebugCode() : null;
        return new SendSmsCodeResponse(expireSeconds, resendInterval, debugCode);
    }

    public UserView changePhone(String token, String phone, String code) {
        UserAccount currentUser = resolveUserByToken(token);
        if (currentUser.isAdmin()) {
            throw new BusinessException(40003, "无权限");
        }

        OffsetDateTime now = OffsetDateTime.now();
        SmsCodeEntry entry = store.findSmsCode(phone, SmsScene.BIND_NEW_PHONE)
                .orElseThrow(() -> new BusinessException(40012, "验证码已过期"));

        if (entry.isExpired(now)) {
            store.deleteSmsCode(phone, SmsScene.BIND_NEW_PHONE);
            throw new BusinessException(40012, "验证码已过期");
        }
        boolean verified = PROVIDER_MANAGED_CODE.equals(entry.getCode())
                ? smsSender.verifyCode(phone, code, SmsScene.BIND_NEW_PHONE)
                : entry.getCode().equals(code);
        if (!verified) {
            throw new BusinessException(40011, "验证码不正确");
        }

        store.deleteSmsCode(phone, SmsScene.BIND_NEW_PHONE);

        store.findUserByPhone(phone)
                .filter(existing -> !existing.getId().equals(currentUser.getId()))
                .ifPresent(existing -> {
                    throw new BusinessException(40036, "该手机号已被其他账号使用");
                });

        UserAccount updated = store.updateUserProfile(currentUser.getId(), phone,
                currentUser.getNickname(), currentUser.getStatus(), now);
        return toUserView(updated);
    }

    public Optional<UserAccount> findUserByToken(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        OffsetDateTime now = OffsetDateTime.now();
        return store.findSession(token)
                .filter(session -> !session.isExpired(now))
                .flatMap(session -> store.findUserById(session.getUserId()));
    }

    private UserAccount resolveUserByToken(String token) {
        if (token == null || token.isBlank()) {
            throw new BusinessException(40001, "未登录");
        }
        OffsetDateTime now = OffsetDateTime.now();
        AuthSession session = store.findSession(token)
                .orElseThrow(() -> new BusinessException(40001, "登录已过期"));
        if (session.isExpired(now)) {
            store.deleteSession(token);
            throw new BusinessException(40001, "登录已过期");
        }
        return store.findUserById(session.getUserId())
                .orElseThrow(() -> new BusinessException(40001, "登录已过期"));
    }

    private String createCode(String phone) {
        if (smsSender.isMockProvider() && MOCK_CODE_WHITELIST.contains(phone)) {
            return "123456";
        }
        return String.format("%06d", RANDOM.nextInt(1_000_000));
    }

    private int defaultTrialTokenQuota() {
        return Math.max(0, platformConfigService.getIntConfig("membership", "freeTrialQuota",
                properties.getQuota().getDefaultTotal()));
    }

    private UserView toUserView(UserAccount user) {
        return UserView.from(user, store.findActiveMembershipStatus(user.getId()));
    }

    private static String cleanRequired(String value, String message) {
        String cleaned = cleanOrNull(value);
        if (cleaned == null) {
            throw new BusinessException(40000, message);
        }
        return cleaned;
    }

    private void checkUserSpike() {
        long now = System.currentTimeMillis();
        long windowStart = now - (long) SPIKE_WINDOW_MINUTES * 60 * 1000;
        recentRegistrations.add(now);
        // 清理窗口外的记录
        while (!recentRegistrations.isEmpty() && recentRegistrations.peek() < windowStart) {
            recentRegistrations.poll();
        }
        int count = recentRegistrations.size();
        if (count >= SPIKE_THRESHOLD) {
            mailService.sendUserSpikeAlert(count, SPIKE_WINDOW_MINUTES);
        }
    }
}
