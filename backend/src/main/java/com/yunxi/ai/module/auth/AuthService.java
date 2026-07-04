package com.yunxi.ai.module.auth;

import com.yunxi.ai.common.api.ErrorCode;
import com.yunxi.ai.common.exception.BusinessException;
import com.yunxi.ai.common.security.AuthTokenResolver;
import com.yunxi.ai.module.auth.dto.AccountStatusResponse;
import com.yunxi.ai.module.auth.dto.AuthResponse;
import com.yunxi.ai.module.auth.dto.EmailRegisterRequest;
import com.yunxi.ai.module.auth.dto.LoginRequest;
import com.yunxi.ai.module.auth.dto.MobileLoginRequest;
import com.yunxi.ai.module.auth.dto.MobileRegisterRequest;
import com.yunxi.ai.module.auth.dto.MobileResetPasswordRequest;
import com.yunxi.ai.module.auth.dto.RegisterRequest;
import com.yunxi.ai.module.auth.dto.ResetPasswordRequest;
import com.yunxi.ai.module.auth.dto.SendEmailCodeRequest;
import com.yunxi.ai.module.auth.dto.SendSmsCodeRequest;
import com.yunxi.ai.module.auth.dto.UserSummaryResponse;
import com.yunxi.ai.module.auth.store.AuthTokenStore;
import com.yunxi.ai.module.auth.store.CaptchaStore;
import com.yunxi.ai.module.system.SystemConfigRepository;
import com.yunxi.ai.module.user.UserAccount;
import com.yunxi.ai.module.user.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

@Service
public class AuthService {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9_]{4,20}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final long TOKEN_TTL_MILLIS = 7L * 24 * 60 * 60 * 1000;
    // 安全修复：登录失败计数锁定，防密码爆破。5 次失败后锁 15 分钟。
    // ponytail: 单实例内存方案，多实例部署需改 Redis；条目自然过期（锁定窗口过后下次失败自动重置计数）
    private static final int LOGIN_FAIL_THRESHOLD = 5;
    private static final long LOGIN_LOCK_MILLIS = 15L * 60 * 1000;
    private static final ConcurrentHashMap<String, LoginAttempt> LOGIN_ATTEMPTS = new ConcurrentHashMap<>();

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CaptchaStore captchaStore;
    private final AuthTokenStore authTokenStore;
    private final SystemConfigRepository systemConfigRepository;
    private final EmailVerificationService emailVerificationService;
    private final SmsVerificationService smsVerificationService;
    private final PasswordCryptoService passwordCryptoService;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       CaptchaStore captchaStore,
                       AuthTokenStore authTokenStore,
                       SystemConfigRepository systemConfigRepository,
                       EmailVerificationService emailVerificationService,
                       SmsVerificationService smsVerificationService,
                       PasswordCryptoService passwordCryptoService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.captchaStore = captchaStore;
        this.authTokenStore = authTokenStore;
        this.systemConfigRepository = systemConfigRepository;
        this.emailVerificationService = emailVerificationService;
        this.smsVerificationService = smsVerificationService;
        this.passwordCryptoService = passwordCryptoService;
    }

    public AuthResponse register(RegisterRequest request) {
        String username = normalizeUsername(request.getUsername());
        String password = passwordCryptoService.decryptIfEncrypted(request.getPassword());
        String confirmPassword = passwordCryptoService.decryptIfEncrypted(request.getConfirmPassword());
        validateUsername(username);
        validatePassword(password);

        if (!password.equals(confirmPassword)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "两次输入的密码不一致");
        }
        validateCaptcha(request.getCaptchaId(), request.getCaptchaCode());

        if (userRepository.existsByUsername(username)) {
            throw new BusinessException(ErrorCode.USERNAME_EXISTS);
        }

        UserAccount user = userRepository.createUser(
                username,
                passwordEncoder.encode(password),
                systemConfigRepository.freeTrialGenerateCount()
        );
        return buildAuthResponse(user);
    }

    public void sendEmailRegisterCode(SendEmailCodeRequest request) {
        String email = normalizeEmail(request.getEmail());
        validateEmail(email);
        if (userRepository.existsByEmail(email)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "该邮箱已注册");
        }
        emailVerificationService.sendRegisterCode(email);
    }

    public void sendResetPasswordCode(SendEmailCodeRequest request) {
        String email = normalizeEmail(request.getEmail());
        validateEmail(email);
        validateCaptcha(request.getCaptchaId(), request.getCaptchaCode());
        if (!userRepository.existsByEmail(email)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "该邮箱尚未绑定账号");
        }
        emailVerificationService.sendResetPasswordCode(email);
    }

    public void sendSmsLoginCode(SendSmsCodeRequest request) {
        String mobile = smsVerificationService.normalizeMobile(request.getMobile());
        smsVerificationService.validateMobile(mobile);
        validateCaptcha(request.getCaptchaId(), request.getCaptchaCode());
        if (!userRepository.existsByMobile(mobile)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "该手机号尚未注册，请先注册账号");
        }
        smsVerificationService.sendLoginCode(mobile);
    }

    public void sendSmsRegisterCode(SendSmsCodeRequest request) {
        String mobile = smsVerificationService.normalizeMobile(request.getMobile());
        smsVerificationService.validateMobile(mobile);
        if (userRepository.existsByMobile(mobile)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "该手机号已注册");
        }
        smsVerificationService.sendLoginCode(mobile);
    }

    public void sendSmsResetPasswordCode(SendSmsCodeRequest request) {
        String mobile = smsVerificationService.normalizeMobile(request.getMobile());
        smsVerificationService.validateMobile(mobile);
        validateCaptcha(request.getCaptchaId(), request.getCaptchaCode());
        if (!userRepository.existsByMobile(mobile)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "该手机号尚未绑定账号");
        }
        smsVerificationService.sendResetPasswordCode(mobile);
    }

    public void resetPassword(ResetPasswordRequest request) {
        String email = normalizeEmail(request.getEmail());
        String newPassword = passwordCryptoService.decryptIfEncrypted(request.getNewPassword());
        String confirmPassword = passwordCryptoService.decryptIfEncrypted(request.getConfirmPassword());
        validateEmail(email);
        validatePassword(newPassword);
        if (!newPassword.equals(confirmPassword)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "两次输入的密码不一致");
        }
        UserAccount user = userRepository.findByLoginAccount(email);
        if (user == null || !email.equalsIgnoreCase(user.getEmail())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "该邮箱尚未绑定账号");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(ErrorCode.USER_DISABLED);
        }
        emailVerificationService.verifyResetPasswordCode(email, request.getEmailCode());
        userRepository.updatePassword(user.getId(), passwordEncoder.encode(newPassword));
    }

    public void mobileResetPassword(MobileResetPasswordRequest request) {
        String mobile = smsVerificationService.normalizeMobile(request.getMobile());
        String newPassword = passwordCryptoService.decryptIfEncrypted(request.getNewPassword());
        String confirmPassword = passwordCryptoService.decryptIfEncrypted(request.getConfirmPassword());
        smsVerificationService.validateMobile(mobile);
        validatePassword(newPassword);
        if (!newPassword.equals(confirmPassword)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "两次输入的密码不一致");
        }
        UserAccount user = userRepository.findByMobile(mobile);
        if (user == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "该手机号尚未绑定账号");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(ErrorCode.USER_DISABLED);
        }
        smsVerificationService.verifyResetPasswordCode(mobile, request.getSmsCode());
        userRepository.updatePassword(user.getId(), passwordEncoder.encode(newPassword));
    }

    public AuthResponse emailRegister(EmailRegisterRequest request) {
        String email = normalizeEmail(request.getEmail());
        String password = passwordCryptoService.decryptIfEncrypted(request.getPassword());
        String confirmPassword = passwordCryptoService.decryptIfEncrypted(request.getConfirmPassword());
        validateEmail(email);
        validatePassword(password);

        if (!password.equals(confirmPassword)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "两次输入的密码不一致");
        }

        if (userRepository.existsByEmail(email)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "该邮箱已注册");
        }
        emailVerificationService.verifyRegisterCode(email, request.getEmailCode());

        String username = generateUsernameFromEmail(email);
        UserAccount user = userRepository.createEmailUser(
                username,
                email,
                passwordEncoder.encode(password),
                systemConfigRepository.freeTrialGenerateCount()
        );
        bindInvite(user.getId(), request.getInviteCode());
        return buildAuthResponse(user);
    }

    public AuthResponse login(LoginRequest request) {
        String account = normalizeUsername(request.getUsername());
        String password = passwordCryptoService.decryptIfEncrypted(request.getPassword());

        if (isEmailAccount(account)) {
            validateEmail(account);
            UserAccount user = userRepository.findByLoginAccount(account);
            if (user != null) {
                validateCaptcha(request.getCaptchaId(), request.getCaptchaCode());
            }
            if (user == null) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "该邮箱尚未注册，请先注册账号");
            }
            return loginExistingUser(user, password);
        }

        if (isMobileAccount(account)) {
            smsVerificationService.validateMobile(account);
            UserAccount user = userRepository.findByMobile(account);
            if (user == null) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "该手机号尚未注册，请先注册账号");
            }
            validateCaptcha(request.getCaptchaId(), request.getCaptchaCode());
            return loginExistingUser(user, password);
        }

        throw new BusinessException(ErrorCode.BAD_REQUEST, "仅支持邮箱或手机号登录");
    }

    public AuthResponse mobileLogin(MobileLoginRequest request) {
        String mobile = smsVerificationService.normalizeMobile(request.getMobile());
        smsVerificationService.validateMobile(mobile);

        UserAccount user = userRepository.findByMobile(mobile);
        if (user == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "该手机号尚未注册，请先注册账号");
        }
        smsVerificationService.verifyLoginCode(mobile, request.getSmsCode());

        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(ErrorCode.USER_DISABLED);
        }
        userRepository.updateLastLoginAt(user.getId());
        return buildAuthResponse(user);
    }

    public AuthResponse mobileRegister(MobileRegisterRequest request) {
        String mobile = smsVerificationService.normalizeMobile(request.getMobile());
        String password = passwordCryptoService.decryptIfEncrypted(request.getPassword());
        String confirmPassword = passwordCryptoService.decryptIfEncrypted(request.getConfirmPassword());
        smsVerificationService.validateMobile(mobile);
        validatePassword(password);
        if (!password.equals(confirmPassword)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "两次输入的密码不一致");
        }
        if (userRepository.existsByMobile(mobile)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "该手机号已注册");
        }
        smsVerificationService.verifyLoginCode(mobile, request.getSmsCode());
        UserAccount user = userRepository.createMobileUser(
                generateUsernameFromMobile(mobile),
                mobile,
                passwordEncoder.encode(password),
                systemConfigRepository.freeTrialGenerateCount()
        );
        bindInvite(user.getId(), request.getInviteCode());
        return buildAuthResponse(user);
    }

    public AccountStatusResponse accountStatus(String account) {
        String normalized = normalizeUsername(account);
        if (!StringUtils.hasText(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请输入账号");
        }
        if (isEmailAccount(normalized)) {
            validateEmail(normalized);
            return new AccountStatusResponse(userRepository.existsByEmail(normalized), true);
        }
        if (isMobileAccount(normalized)) {
            smsVerificationService.validateMobile(normalized);
            return new AccountStatusResponse(userRepository.existsByMobile(normalized), false);
        }
        throw new BusinessException(ErrorCode.BAD_REQUEST, "请输入正确的邮箱或手机号");
    }

    private AuthResponse loginExistingUser(UserAccount user, String password) {
        String lockKey = loginLockKey(user);
        // 安全修复：锁定检查 - 失败次数超阈值且未过锁定窗口直接拒绝
        LoginAttempt attempt = LOGIN_ATTEMPTS.get(lockKey);
        if (attempt != null && attempt.failCount >= LOGIN_FAIL_THRESHOLD
                && System.currentTimeMillis() - attempt.lastFailAt < LOGIN_LOCK_MILLIS) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "登录失败次数过多，请 15 分钟后再试");
        }

        if (user == null || !passwordEncoder.matches(password, user.getPasswordHash())) {
            recordLoginFailure(lockKey);
            throw new BusinessException(ErrorCode.PASSWORD_ERROR);
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(ErrorCode.USER_DISABLED);
        }

        // 登录成功：清空失败计数
        LOGIN_ATTEMPTS.remove(lockKey);
        userRepository.updateLastLoginAt(user.getId());
        return buildAuthResponse(user);
    }

    private String loginLockKey(UserAccount user) {
        // ponytail: 用 username/mobile/email 任一作为锁键，避免不同入口爆破同一账号
        String key = user.getMobile();
        if (!StringUtils.hasText(key)) {
            key = user.getEmail();
        }
        if (!StringUtils.hasText(key)) {
            key = user.getUsername();
        }
        return key == null ? String.valueOf(user.getId()) : key.toLowerCase(Locale.ROOT);
    }

    private void recordLoginFailure(String lockKey) {
        long now = System.currentTimeMillis();
        LOGIN_ATTEMPTS.compute(lockKey, (k, existing) -> {
            if (existing == null || now - existing.lastFailAt > LOGIN_LOCK_MILLIS) {
                return new LoginAttempt(1, now);
            }
            return new LoginAttempt(existing.failCount + 1, now);
        });
    }

    public void logout(String authorization) {
        String token = resolveToken(authorization);
        authTokenStore.remove(token);
    }

    private void validateCaptcha(String captchaId, String captchaCode) {
        if (!captchaStore.validateAndRemove(captchaId, captchaCode)) {
            throw new BusinessException(ErrorCode.CAPTCHA_ERROR);
        }
    }

    private AuthResponse buildAuthResponse(UserAccount user) {
        String token = UUID.randomUUID().toString().replace("-", "");
        authTokenStore.save(token, user.getId(), TOKEN_TTL_MILLIS);
        return new AuthResponse(token, UserSummaryResponse.from(user));
    }

    private String normalizeUsername(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeEmail(String email) {
        return emailVerificationService.normalizeEmail(email);
    }

    private boolean isEmailAccount(String account) {
        return account != null && account.contains("@");
    }

    private boolean isMobileAccount(String account) {
        return account != null && account.matches("^1[3-9]\\d{9}$");
    }

    private void validateUsername(String username) {
        if (!USERNAME_PATTERN.matcher(username).matches()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "用户名需为4到20位字母、数字或下划线");
        }
    }

    private void validateEmail(String email) {
        if (!StringUtils.hasText(email) || email.length() > 100 || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "邮箱格式错误");
        }
    }

    private void validatePassword(String password) {
        if (!StringUtils.hasText(password)
                || password.length() < 8
                || password.length() > 16) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "密码需为8到16位");
        }
    }

    private String resolveToken(String authorization) {
        return AuthTokenResolver.resolve(authorization);
    }

    private String generateUsernameFromEmail(String email) {
        String prefix = email.split("@", 2)[0].replaceAll("[^A-Za-z0-9_]", "_").toLowerCase(Locale.ROOT);
        if (prefix.length() < 4) {
            prefix = "user_" + prefix;
        }
        if (prefix.length() > 14) {
            prefix = prefix.substring(0, 14);
        }
        String candidate = prefix;
        int suffix = 1;
        while (userRepository.existsByUsername(candidate)) {
            candidate = prefix + "_" + suffix;
            if (candidate.length() > 20) {
                candidate = prefix.substring(0, Math.min(prefix.length(), 20 - String.valueOf(suffix).length() - 1)) + "_" + suffix;
            }
            suffix++;
        }
        return candidate;
    }

    private String generateUsernameFromMobile(String mobile) {
        String suffix = mobile.length() > 4 ? mobile.substring(mobile.length() - 4) : mobile;
        String prefix = "m" + mobile.substring(0, Math.min(mobile.length(), 7)) + suffix;
        String candidate = prefix;
        int index = 1;
        while (userRepository.existsByUsername(candidate)) {
            candidate = prefix + "_" + index;
            if (candidate.length() > 20) {
                candidate = prefix.substring(0, Math.min(prefix.length(), 20 - String.valueOf(index).length() - 1)) + "_" + index;
            }
            index++;
        }
        return candidate;
    }

    private void bindInvite(Long userId, String inviteCode) {
        if (userId == null || !StringUtils.hasText(inviteCode)) {
            return;
        }
        String normalizedCode = inviteCode.trim().toUpperCase(Locale.ROOT);
        Long inviterUserId = userRepository.findActiveAgentIdByInviteCode(normalizedCode);
        if (inviterUserId != null) {
            userRepository.bindInviter(userId, inviterUserId);
        }
    }

    /** 登录失败计数 + 最后失败时间，无锁内存方案。 */
    private static class LoginAttempt {
        final int failCount;
        final long lastFailAt;
        LoginAttempt(int failCount, long lastFailAt) {
            this.failCount = failCount;
            this.lastFailAt = lastFailAt;
        }
    }
}
