package com.yunxi.ai.module.auth;

import com.yunxi.ai.common.api.ErrorCode;
import com.yunxi.ai.common.exception.BusinessException;
import com.yunxi.ai.module.system.SystemConfigRepository;
import com.yunxi.ai.module.system.dto.SmsConfigResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class SmsVerificationService {

    private static final Logger log = LoggerFactory.getLogger(SmsVerificationService.class);
    private static final String SCENE_LOGIN = "LOGIN";
    private static final String SCENE_CHANGE_MOBILE = "CHANGE_MOBILE";
    private static final String SCENE_RESET_PASSWORD = "RESET_PASSWORD";
    private static final String SCENE_BIND_MOBILE = "BIND_MOBILE";
    private static final String SCENE_VERIFY_BOUND_MOBILE = "VERIFY_BOUND_MOBILE";
    private static final long SEND_INTERVAL_SECONDS = 60;
    private static final Pattern MOBILE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");

    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final SystemConfigRepository systemConfigRepository;
    private final AliyunDypnsClient aliyunDypnsClient;
    private final SecureRandom random = new SecureRandom();

    public SmsVerificationService(JdbcTemplate jdbcTemplate,
                                  PasswordEncoder passwordEncoder,
                                  SystemConfigRepository systemConfigRepository,
                                  AliyunDypnsClient aliyunDypnsClient) {
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
        this.systemConfigRepository = systemConfigRepository;
        this.aliyunDypnsClient = aliyunDypnsClient;
    }

    public void sendLoginCode(String mobile) {
        sendCode(mobile, SCENE_LOGIN);
    }

    public void verifyLoginCode(String mobile, String code) {
        verifyCode(normalizeMobile(mobile), code, SCENE_LOGIN);
    }

    public void sendBindMobileCode(String mobile) {
        sendCode(mobile, SCENE_BIND_MOBILE);
    }

    public void verifyBindMobileCode(String mobile, String code) {
        verifyCode(normalizeMobile(mobile), code, SCENE_BIND_MOBILE);
    }

    public void sendChangeMobileCode(String mobile) {
        sendCode(mobile, SCENE_CHANGE_MOBILE);
    }

    public void verifyChangeMobileCode(String mobile, String code) {
        verifyCode(normalizeMobile(mobile), code, SCENE_CHANGE_MOBILE);
    }

    public void sendResetPasswordCode(String mobile) {
        sendCode(mobile, SCENE_RESET_PASSWORD);
    }

    public void verifyResetPasswordCode(String mobile, String code) {
        verifyCode(normalizeMobile(mobile), code, SCENE_RESET_PASSWORD);
    }

    public void sendVerifyBoundMobileCode(String mobile) {
        sendCode(mobile, SCENE_VERIFY_BOUND_MOBILE);
    }

    public void verifyBoundMobileCode(String mobile, String code) {
        verifyCode(normalizeMobile(mobile), code, SCENE_VERIFY_BOUND_MOBILE);
    }

    public String normalizeMobile(String mobile) {
        return mobile == null ? "" : mobile.trim();
    }

    public void validateMobile(String mobile) {
        if (!StringUtils.hasText(mobile) || !MOBILE_PATTERN.matcher(mobile).matches()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "手机号格式错误");
        }
    }

    private void sendCode(String mobile, String scene) {
        String normalizedMobile = normalizeMobile(mobile);
        validateMobile(normalizedMobile);
        ensureSendInterval(normalizedMobile, scene);

        SmsConfigResponse smsConfig = systemConfigRepository.smsConfig(scene);
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(Math.max(smsConfig.getCodeExpireMinutes() == null ? 10 : smsConfig.getCodeExpireMinutes(), 1));
        String fallbackCode = String.format("%06d", random.nextInt(1000000));
        String code = sendSms(normalizedMobile, fallbackCode, smsConfig);
        jdbcTemplate.update(
                "INSERT INTO sms_verification_code (mobile, scene, code_hash, expires_at) VALUES (?, ?, ?, ?)",
                normalizedMobile,
                scene,
                passwordEncoder.encode(code),
                Timestamp.valueOf(expiresAt)
        );
    }

    private void ensureSendInterval(String mobile, String scene) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sms_verification_code WHERE mobile = ? AND scene = ? AND created_at > DATE_SUB(NOW(), INTERVAL ? SECOND)",
                Integer.class,
                mobile,
                scene,
                SEND_INTERVAL_SECONDS
        );
        if (count != null && count > 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "短信验证码发送过于频繁，请稍后再试");
        }
    }

    private void verifyCode(String mobile, String code, String scene) {
        validateMobile(mobile);
        String normalizedCode = code == null ? "" : code.trim();
        List<CodeRecord> records = jdbcTemplate.query(
                "SELECT id, code_hash FROM sms_verification_code " +
                        "WHERE mobile = ? AND scene = ? AND used_at IS NULL AND expires_at > NOW() " +
                        "ORDER BY id DESC LIMIT 1",
                (rs, rowNum) -> new CodeRecord(rs.getLong("id"), rs.getString("code_hash")),
                mobile,
                scene
        );
        if (records.isEmpty() || !passwordEncoder.matches(normalizedCode, records.get(0).codeHash)) {
            // 安全修复：验证码错误即作废，防止 6 位验证码被暴力枚举（100 万种组合）
            if (!records.isEmpty()) {
                jdbcTemplate.update("UPDATE sms_verification_code SET used_at = NOW() WHERE id = ?", records.get(0).id);
            }
            throw new BusinessException(ErrorCode.BAD_REQUEST, "短信验证码错误或已过期");
        }
        jdbcTemplate.update("UPDATE sms_verification_code SET used_at = NOW() WHERE id = ?", records.get(0).id);
    }

    private String sendSms(String mobile, String code, SmsConfigResponse smsConfig) {
        boolean enabled = smsConfig.getEnabled() != null && smsConfig.getEnabled() == 1;
        String signName = smsConfig.getSignName();
        String templateCode = smsConfig.getTemplateCode();
        if (!enabled) {
            // 安全修复：不打印明文验证码到日志，仅记录手机号和掩码后的码（前 1 位 + ***）
            // ponytail: 开发环境需要看码可临时改成 log.info("code={}", code) 但禁止提交
            log.info("短信服务未启用，预留发送验证码 mobile={}, codePrefix={}***, signName={}, templateCode={}",
                    maskMobile(mobile), code.length() > 0 ? code.substring(0, 1) : "", signName, templateCode);
            return code;
        }
        if (isAliyunProvider(smsConfig.getProvider())) {
            String verifyCode = aliyunDypnsClient.sendVerifyCode(mobile, smsConfig, systemConfigRepository.smsAccessKeySecret());
            log.info("阿里云短信验证码已发送 mobile={}, signName={}, templateCode={}",
                    maskMobile(mobile), signName, templateCode);
            return verifyCode;
        }
        throw new BusinessException(ErrorCode.BAD_REQUEST, "短信供应商暂不支持，请在后台选择阿里云短信或阿里云号码认证");
    }

    private boolean isAliyunProvider(String provider) {
        if (!StringUtils.hasText(provider)) {
            return true;
        }
        String value = provider.trim().toUpperCase();
        return "ALIYUN".equals(value) || "ALIYUN_SMS".equals(value) || "DYSMS".equals(value)
                || "ALIYUN_DYPNS".equals(value) || "DYPNS".equals(value);
    }

    private String maskMobile(String mobile) {
        if (mobile == null || mobile.length() < 7) {
            return "";
        }
        return mobile.substring(0, 3) + "****" + mobile.substring(mobile.length() - 4);
    }

    private static class CodeRecord {
        private final Long id;
        private final String codeHash;

        private CodeRecord(Long id, String codeHash) {
            this.id = id;
            this.codeHash = codeHash;
        }
    }
}
