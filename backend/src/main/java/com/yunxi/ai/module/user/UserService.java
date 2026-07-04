package com.yunxi.ai.module.user;

import com.yunxi.ai.common.api.ErrorCode;
import com.yunxi.ai.common.exception.BusinessException;
import com.yunxi.ai.common.security.AuthTokenResolver;
import com.yunxi.ai.common.security.CurrentUser;
import com.yunxi.ai.module.auth.EmailVerificationService;
import com.yunxi.ai.module.auth.PasswordCryptoService;
import com.yunxi.ai.module.auth.SmsVerificationService;
import com.yunxi.ai.module.auth.dto.UserSummaryResponse;
import com.yunxi.ai.module.auth.store.AuthTokenStore;
import com.yunxi.ai.module.auth.store.CaptchaStore;
import com.yunxi.ai.module.user.dto.BindMobileRequest;
import com.yunxi.ai.module.user.dto.BindEmailRequest;
import com.yunxi.ai.module.user.dto.ChangePasswordRequest;
import com.yunxi.ai.module.user.dto.SendBindMobileCodeRequest;
import com.yunxi.ai.module.user.dto.SendBindEmailCodeRequest;
import com.yunxi.ai.module.user.dto.SendUnbindEmailCodeRequest;
import com.yunxi.ai.module.user.dto.UnbindEmailRequest;
import com.yunxi.ai.module.user.dto.UpdateNicknameRequest;
import com.yunxi.ai.module.user.dto.UpdateUsernameRequest;
import com.yunxi.ai.module.user.dto.AgentCenterResponse;
import com.yunxi.ai.module.user.dto.AgentCustomersResponse;
import com.yunxi.ai.module.user.dto.AgentFansResponse;
import com.yunxi.ai.module.user.dto.AgentInviteResponse;
import com.yunxi.ai.module.user.dto.AgentIncomeResponse;
import com.yunxi.ai.module.user.dto.AgentRewardOrdersResponse;
import com.yunxi.ai.module.user.dto.AlipayAccountRequest;
import com.yunxi.ai.module.user.dto.UserCenterResponse;
import com.yunxi.ai.module.user.dto.WithdrawalCreateRequest;
import com.yunxi.ai.module.user.dto.WithdrawalSummaryResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final WithdrawalRepository withdrawalRepository;
    private final AgentIncomeRepository agentIncomeRepository;
    private final AuthTokenStore authTokenStore;
    private final CaptchaStore captchaStore;
    private final PasswordEncoder passwordEncoder;
    private final EmailVerificationService emailVerificationService;
    private final SmsVerificationService smsVerificationService;
    private final PasswordCryptoService passwordCryptoService;
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9_]{4,20}$");
    private static final long MAX_AVATAR_SIZE = 20L * 1024L * 1024L;
    private static final int AVATAR_IMAGE_SIZE = 320;
    private static final float AVATAR_JPEG_QUALITY = 0.82f;
    private static final long AGENT_READ_CACHE_TTL_MS = 10_000L;
    private final Map<String, CacheEntry<?>> agentReadCache = new ConcurrentHashMap<String, CacheEntry<?>>();

    public UserService(UserRepository userRepository,
                       WithdrawalRepository withdrawalRepository,
                       AgentIncomeRepository agentIncomeRepository,
                       AuthTokenStore authTokenStore,
                       CaptchaStore captchaStore,
                       PasswordEncoder passwordEncoder,
                       EmailVerificationService emailVerificationService,
                       SmsVerificationService smsVerificationService,
                       PasswordCryptoService passwordCryptoService) {
        this.userRepository = userRepository;
        this.withdrawalRepository = withdrawalRepository;
        this.agentIncomeRepository = agentIncomeRepository;
        this.authTokenStore = authTokenStore;
        this.captchaStore = captchaStore;
        this.passwordEncoder = passwordEncoder;
        this.emailVerificationService = emailVerificationService;
        this.smsVerificationService = smsVerificationService;
        this.passwordCryptoService = passwordCryptoService;
    }

    public UserSummaryResponse profile() {
        Long userId = CurrentUser.getUserId();
        if (userId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        UserAccount user = userRepository.findById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(ErrorCode.USER_DISABLED);
        }

        return UserSummaryResponse.from(user);
    }

    public UserCenterResponse center(String authorization) {
        UserCenterResponse response = new UserCenterResponse();
        response.setMenus(userRepository.findProfileMenus());

        String token = AuthTokenResolver.resolve(authorization);
        if (!StringUtils.hasText(token)) {
            return response;
        }

        Long userId = authTokenStore.getUserId(token);
        if (userId == null) {
            return response;
        }

        UserAccount user = userRepository.findById(userId);
        if (user != null && user.getStatus() != null && user.getStatus() == 1) {
            response.setUser(UserSummaryResponse.from(user));
            response.setAgent(agentCenter(user));
        }

        return response;
    }

    private AgentCenterResponse agentCenter(UserAccount user) {
        AgentCenterResponse response = new AgentCenterResponse();
        response.setActive(user.getIsAgent() != null && user.getIsAgent() == 1 ? 1 : 0);
        response.setLevel(user.getAgentLevel());
        response.setExpireTime(user.getAgentExpireTime());
        response.setWithdrawableIncome(userRepository.withdrawableAgentIncome(user.getId()));
        response.setTotalCustomers(userRepository.countInvitedCustomers(user.getId()));
        response.setTotalWithdraw(withdrawalRepository.totalWithdrawalAmount(user.getId()));
        response.setTotalIncome(userRepository.totalAgentIncome(user.getId()));
        return response;
    }

    public AgentIncomeResponse agentIncome(String status, String timeRange) {
        UserAccount user = currentActiveUser();
        assertActiveAgent(user);
        String cacheKey = "income:" + user.getId() + ":" + normalizeCachePart(status) + ":" + normalizeCachePart(timeRange);
        return cachedAgentRead(cacheKey, () -> {
            AgentIncomeResponse response = new AgentIncomeResponse();
            response.setTotalIncome(agentIncomeRepository.totalIncome(user.getId()));
            response.setWithdrawableIncome(withdrawalRepository.withdrawableIncome(user.getId()));
            response.setWithdrawnIncome(agentIncomeRepository.withdrawnIncome(user.getId()));
            response.setRecords(agentIncomeRepository.records(user.getId(), status, timeRange));
            return response;
        });
    }

    public AgentFansResponse agentFans(String status) {
        UserAccount user = currentActiveUser();
        assertActiveAgent(user);
        return userRepository.agentFans(user.getId(), status);
    }

    public AgentCustomersResponse agentCustomers() {
        UserAccount user = currentActiveUser();
        assertActiveAgent(user);
        String cacheKey = "customers:" + user.getId();
        return cachedAgentRead(cacheKey, () -> userRepository.agentCustomers(user.getId()));
    }

    public AgentRewardOrdersResponse agentRewardOrders(String status, String timeRange) {
        UserAccount user = currentActiveUser();
        assertActiveAgent(user);
        String cacheKey = "reward-orders:" + user.getId() + ":" + normalizeCachePart(status) + ":" + normalizeCachePart(timeRange);
        return cachedAgentRead(cacheKey, () -> agentIncomeRepository.rewardOrders(user.getId(), status, timeRange));
    }

    public AgentInviteResponse agentInvite() {
        UserAccount user = currentActiveUser();
        if (user.getIsAgent() == null || user.getIsAgent() != 1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请先开通代理");
        }
        String inviteCode = userRepository.findInviteCode(user.getId());
        if (!StringUtils.hasText(inviteCode)) {
            inviteCode = generateInviteCode(user.getId());
            userRepository.updateInviteCode(user.getId(), inviteCode);
        }
        AgentInviteResponse response = new AgentInviteResponse();
        response.setInviteCode(inviteCode);
        return response;
    }

    public void changePassword(ChangePasswordRequest request) {
        UserAccount user = currentActiveUser();
        String oldPassword = passwordCryptoService.decryptIfEncrypted(request.getOldPassword());
        String newPassword = passwordCryptoService.decryptIfEncrypted(request.getNewPassword());
        String confirmPassword = passwordCryptoService.decryptIfEncrypted(request.getConfirmPassword());
        if (!passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.PASSWORD_ERROR, "原密码错误");
        }
        if (!newPassword.equals(confirmPassword)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "两次输入的密码不一致");
        }
        validatePassword(newPassword);
        userRepository.updatePassword(user.getId(), passwordEncoder.encode(newPassword));
    }

    public UserSummaryResponse updateNickname(UpdateNicknameRequest request) {
        UserAccount user = currentActiveUser();
        String nickname = request.getNickname() == null ? "" : request.getNickname().trim();
        if (!StringUtils.hasText(nickname)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "昵称不能为空");
        }
        if (nickname.length() > 20) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "昵称不能超过20个字");
        }
        userRepository.updateNickname(user.getId(), nickname);
        UserAccount updated = userRepository.findById(user.getId());
        return UserSummaryResponse.from(updated);
    }

    public UserSummaryResponse updateUsername(UpdateUsernameRequest request) {
        UserAccount user = currentActiveUser();
        String username = request.getUsername() == null ? "" : request.getUsername().trim().toLowerCase(java.util.Locale.ROOT);
        if (!USERNAME_PATTERN.matcher(username).matches()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "用户名需为4到20位字母、数字或下划线");
        }
        if (!username.equalsIgnoreCase(user.getUsername()) && userRepository.existsByUsernameExceptUser(username, user.getId())) {
            throw new BusinessException(ErrorCode.USERNAME_EXISTS);
        }
        userRepository.updateUsername(user.getId(), username);
        UserAccount updated = userRepository.findById(user.getId());
        return UserSummaryResponse.from(updated);
    }

    public UserSummaryResponse updateAvatar(MultipartFile file) throws IOException {
        UserAccount user = currentActiveUser();
        String oldAvatarUrl = user.getAvatarUrl();
        String avatarUrl = saveAvatarImage(file);
        userRepository.updateAvatarUrl(user.getId(), avatarUrl);
        deleteOldAvatarImage(oldAvatarUrl);
        UserAccount updated = userRepository.findById(user.getId());
        return UserSummaryResponse.from(updated);
    }

    public void sendBindEmailCode(SendBindEmailCodeRequest request) {
        UserAccount user = currentActiveUser();
        String email = normalizeAndValidateEmail(request.getEmail());
        if (email.equalsIgnoreCase(user.getEmail())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "新邮箱不能与当前邮箱相同");
        }
        if (userRepository.existsByEmailExceptUser(email, user.getId())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "该邮箱已被其他账号绑定");
        }
        emailVerificationService.sendBindEmailCode(email);
    }

    public UserSummaryResponse bindEmail(BindEmailRequest request) {
        UserAccount user = currentActiveUser();
        String email = normalizeAndValidateEmail(request.getEmail());
        if (userRepository.existsByEmailExceptUser(email, user.getId())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "该邮箱已被其他账号绑定");
        }
        emailVerificationService.verifyBindEmailCode(email, request.getEmailCode());
        userRepository.updateEmail(user.getId(), email);
        UserAccount updated = userRepository.findById(user.getId());
        return UserSummaryResponse.from(updated);
    }

    public UserSummaryResponse updateAlipayAccount(AlipayAccountRequest request) {
        UserAccount user = currentActiveUser();
        String realName = request.getRealName() == null ? "" : request.getRealName().trim();
        String account = request.getAccount() == null ? "" : request.getAccount().trim();
        if (!StringUtils.hasText(realName) || realName.length() > 50) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请输入正确的收款姓名");
        }
        if (!StringUtils.hasText(account) || account.length() > 100) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请输入正确的支付宝账号");
        }
        userRepository.updateAlipayAccount(user.getId(), realName, account);
        UserAccount updated = userRepository.findById(user.getId());
        return UserSummaryResponse.from(updated);
    }

    public WithdrawalSummaryResponse withdrawalSummary() {
        return withdrawalSummary(false);
    }

    public WithdrawalSummaryResponse withdrawalSummary(boolean all) {
        UserAccount user = currentActiveUser();
        assertActiveAgent(user);
        WithdrawalSummaryResponse response = new WithdrawalSummaryResponse();
        response.setWithdrawableIncome(withdrawalRepository.withdrawableIncome(user.getId()));
        response.setAlipayRealName(user.getAlipayRealName());
        response.setAlipayAccount(user.getAlipayAccount());
        response.setRecords(withdrawalRepository.findUserWithdrawals(user.getId(), all));
        return response;
    }

    @org.springframework.transaction.annotation.Transactional
    public WithdrawalSummaryResponse createWithdrawal(WithdrawalCreateRequest request) {
        UserAccount user = currentActiveUser();
        assertActiveAgent(user);
        if (!StringUtils.hasText(user.getAlipayRealName()) || !StringUtils.hasText(user.getAlipayAccount())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请先在个人设置里绑定支付宝收款账户");
        }
        BigDecimal amount = request == null ? null : request.getAmount();
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "提现金额必须大于0");
        }
        amount = amount.setScale(2, BigDecimal.ROUND_HALF_UP);
        // 安全修复：先锁住用户佣金记录行，串行化并发提现，再校验可提现金额
        withdrawalRepository.lockCommissionRecords(user.getId());
        BigDecimal available = withdrawalRepository.withdrawableIncome(user.getId()).setScale(2, BigDecimal.ROUND_HALF_UP);
        if (amount.compareTo(available) > 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "提现金额不能超过可提现收入");
        }
        withdrawalRepository.createWithdrawal(buildWithdrawalOrderNo(), user, amount);
        clearAgentReadCache(user.getId());
        return withdrawalSummary();
    }

    @SuppressWarnings("unchecked")
    private <T> T cachedAgentRead(String key, CacheLoader<T> loader) {
        long now = System.currentTimeMillis();
        CacheEntry<?> cached = agentReadCache.get(key);
        if (cached != null && now < cached.expireAt) {
            return (T) cached.value;
        }
        synchronized (agentReadCache) {
            now = System.currentTimeMillis();
            cached = agentReadCache.get(key);
            if (cached != null && now < cached.expireAt) {
                return (T) cached.value;
            }
            T value = loader.load();
            agentReadCache.put(key, new CacheEntry<T>(value, now + AGENT_READ_CACHE_TTL_MS));
            return value;
        }
    }

    private String normalizeCachePart(String value) {
        return StringUtils.hasText(value) ? value.trim().toUpperCase(Locale.ROOT) : "ALL";
    }

    private void clearAgentReadCache(Long userId) {
        if (userId == null) {
            return;
        }
        String prefix = ":" + userId + ":";
        String suffix = ":" + userId;
        agentReadCache.keySet().removeIf(key -> key.contains(prefix) || key.endsWith(suffix));
    }

    private interface CacheLoader<T> {
        T load();
    }

    private static class CacheEntry<T> {
        private final T value;
        private final long expireAt;

        private CacheEntry(T value, long expireAt) {
            this.value = value;
            this.expireAt = expireAt;
        }
    }

    public void sendBindMobileCode(SendBindMobileCodeRequest request) {
        UserAccount user = currentActiveUser();
        String mobile = normalizeAndValidateMobile(request.getMobile());
        if (mobile.equals(user.getMobile())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "新手机号不能与当前手机号相同");
        }
        if (userRepository.existsByMobileExceptUser(mobile, user.getId())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "该手机号已被其他账号绑定");
        }
        validateCaptchaOnly(request.getCaptchaId(), request.getCaptchaCode());
        if (StringUtils.hasText(user.getMobile())) {
            smsVerificationService.sendChangeMobileCode(mobile);
        } else {
            smsVerificationService.sendBindMobileCode(mobile);
        }
    }

    public UserSummaryResponse bindMobile(BindMobileRequest request) {
        UserAccount user = currentActiveUser();
        String mobile = normalizeAndValidateMobile(request.getMobile());
        if (userRepository.existsByMobileExceptUser(mobile, user.getId())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "该手机号已被其他账号绑定");
        }
        validateCaptcha(request.getCaptchaId(), request.getCaptchaCode());
        if (StringUtils.hasText(user.getMobile())) {
            smsVerificationService.verifyChangeMobileCode(mobile, request.getSmsCode());
        } else {
            smsVerificationService.verifyBindMobileCode(mobile, request.getSmsCode());
        }
        userRepository.updateMobile(user.getId(), mobile);
        UserAccount updated = userRepository.findById(user.getId());
        return UserSummaryResponse.from(updated);
    }

    public void sendUnbindEmailCode(SendUnbindEmailCodeRequest request) {
        UserAccount user = currentActiveUser();
        if (!StringUtils.hasText(user.getEmail())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "当前账号未绑定邮箱");
        }
        validateCaptcha(request.getCaptchaId(), request.getCaptchaCode());
        emailVerificationService.sendUnbindEmailCode(user.getEmail());
    }

    public UserSummaryResponse unbindEmail(UnbindEmailRequest request) {
        UserAccount user = currentActiveUser();
        if (!StringUtils.hasText(user.getEmail())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "当前账号未绑定邮箱");
        }
        validateCaptcha(request.getCaptchaId(), request.getCaptchaCode());
        emailVerificationService.verifyUnbindEmailCode(user.getEmail(), request.getEmailCode());
        userRepository.clearEmail(user.getId());
        UserAccount updated = userRepository.findById(user.getId());
        return UserSummaryResponse.from(updated);
    }

    private UserAccount currentActiveUser() {
        Long userId = CurrentUser.getUserId();
        if (userId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        UserAccount user = userRepository.findById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(ErrorCode.USER_DISABLED);
        }
        return user;
    }

    private void validatePassword(String password) {
        if (!StringUtils.hasText(password)
                || password.length() < 8
                || password.length() > 16) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "密码需为8到16位");
        }
    }

    private String normalizeAndValidateEmail(String email) {
        String normalized = emailVerificationService.normalizeEmail(email);
        if (!EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "邮箱格式不正确");
        }
        return normalized;
    }

    private String normalizeAndValidateMobile(String mobile) {
        String normalized = smsVerificationService.normalizeMobile(mobile);
        smsVerificationService.validateMobile(normalized);
        return normalized;
    }

    private String saveAvatarImage(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请选择头像图片");
        }
        if (file.getSize() > MAX_AVATAR_SIZE) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "头像图片不能超过20MB");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "只能上传图片文件");
        }

        BufferedImage source;
        try (InputStream inputStream = file.getInputStream()) {
            source = ImageIO.read(inputStream);
        }
        if (source == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "头像图片格式不支持");
        }

        BufferedImage avatarImage = cropAndResizeAvatar(source);
        String filename = "avatar-" + UUID.randomUUID().toString().replace("-", "") + ".jpg";
        Path uploadDir = Paths.get(System.getProperty("user.dir"), "uploads", "images").toAbsolutePath().normalize();
        Files.createDirectories(uploadDir);
        Path target = uploadDir.resolve(filename).normalize();
        if (!target.startsWith(uploadDir)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "头像文件路径异常");
        }
        writeCompressedJpeg(avatarImage, target);
        return "/uploads/images/" + filename;
    }

    private BufferedImage cropAndResizeAvatar(BufferedImage source) {
        int cropSize = Math.min(source.getWidth(), source.getHeight());
        int cropX = Math.max(0, (source.getWidth() - cropSize) / 2);
        int cropY = Math.max(0, (source.getHeight() - cropSize) / 2);

        BufferedImage target = new BufferedImage(AVATAR_IMAGE_SIZE, AVATAR_IMAGE_SIZE, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = target.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, AVATAR_IMAGE_SIZE, AVATAR_IMAGE_SIZE);
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.drawImage(
                    source,
                    0,
                    0,
                    AVATAR_IMAGE_SIZE,
                    AVATAR_IMAGE_SIZE,
                    cropX,
                    cropY,
                    cropX + cropSize,
                    cropY + cropSize,
                    null
            );
        } finally {
            graphics.dispose();
        }
        return target;
    }

    private void writeCompressedJpeg(BufferedImage image, Path target) throws IOException {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpg");
        if (!writers.hasNext()) {
            ImageIO.write(image, "jpg", target.toFile());
            return;
        }
        ImageWriter writer = writers.next();
        try (ImageOutputStream output = ImageIO.createImageOutputStream(target.toFile())) {
            ImageWriteParam params = writer.getDefaultWriteParam();
            if (params.canWriteCompressed()) {
                params.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                params.setCompressionQuality(AVATAR_JPEG_QUALITY);
            }
            writer.setOutput(output);
            writer.write(null, new IIOImage(image, null, null), params);
        } finally {
            writer.dispose();
        }
    }

    private void deleteOldAvatarImage(String avatarUrl) {
        if (!StringUtils.hasText(avatarUrl) || !avatarUrl.startsWith("/uploads/images/avatar-")) {
            return;
        }
        String filename = avatarUrl.substring("/uploads/images/".length());
        if (filename.contains("/") || filename.contains("\\") || filename.contains("..")) {
            return;
        }
        try {
            Path uploadDir = Paths.get(System.getProperty("user.dir"), "uploads", "images").toAbsolutePath().normalize();
            Path target = uploadDir.resolve(filename).normalize();
            if (target.startsWith(uploadDir)) {
                Files.deleteIfExists(target);
            }
        } catch (IOException ignored) {
            // 头像记录已更新，旧文件清理失败不影响用户继续使用新头像。
        }
    }

    private void validateCaptcha(String captchaId, String captchaCode) {
        if (!captchaStore.validateAndRemove(captchaId, captchaCode)) {
            throw new BusinessException(ErrorCode.CAPTCHA_ERROR);
        }
    }

    private void validateCaptchaOnly(String captchaId, String captchaCode) {
        if (!captchaStore.validate(captchaId, captchaCode)) {
            throw new BusinessException(ErrorCode.CAPTCHA_ERROR);
        }
    }

    private void assertActiveAgent(UserAccount user) {
        if (user.getIsAgent() == null || user.getIsAgent() != 1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请先开通代理");
        }
    }

    private String buildWithdrawalOrderNo() {
        return "TX" + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
    }

    private String generateInviteCode(Long userId) {
        String prefix = Long.toString(userId, 36).toUpperCase(Locale.ROOT);
        for (int i = 0; i < 20; i++) {
            String candidate = "YX" + prefix + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase(Locale.ROOT);
            if (!userRepository.inviteCodeExists(candidate)) {
                return candidate;
            }
        }
        return "YX" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(Locale.ROOT);
    }
}
