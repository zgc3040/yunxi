package com.yunxi.ai.module.auth;

import com.yunxi.ai.common.api.ErrorCode;
import com.yunxi.ai.common.exception.BusinessException;
import com.yunxi.ai.module.system.MailDeliveryService;
import com.yunxi.ai.module.system.SystemConfigRepository;
import com.yunxi.ai.module.system.dto.MailConfigResponse;
import com.yunxi.ai.module.system.dto.MailTemplateResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.HashMap;
import java.util.Map;

@Service
public class EmailVerificationService {

    private static final String SCENE_REGISTER = "REGISTER";
    private static final String SCENE_BIND_EMAIL = "BIND_EMAIL";
    private static final String SCENE_UNBIND_EMAIL = "UNBIND_EMAIL";
    private static final String SCENE_RESET_PASSWORD = "RESET_PASSWORD";
    private static final long SEND_INTERVAL_SECONDS = 60;

    private final JdbcTemplate jdbcTemplate;
    private final SystemConfigRepository systemConfigRepository;
    private final MailDeliveryService mailDeliveryService;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom random = new SecureRandom();

    public EmailVerificationService(JdbcTemplate jdbcTemplate,
                                    SystemConfigRepository systemConfigRepository,
                                    MailDeliveryService mailDeliveryService,
                                    PasswordEncoder passwordEncoder) {
        this.jdbcTemplate = jdbcTemplate;
        this.systemConfigRepository = systemConfigRepository;
        this.mailDeliveryService = mailDeliveryService;
        this.passwordEncoder = passwordEncoder;
    }

    public void sendRegisterCode(String email) {
        sendCode(email, SCENE_REGISTER, "邮箱注册验证码");
    }

    public void sendBindEmailCode(String email) {
        sendCode(email, SCENE_BIND_EMAIL, "邮箱绑定验证码");
    }

    public void sendUnbindEmailCode(String email) {
        sendCode(email, SCENE_UNBIND_EMAIL, "邮箱解绑验证码");
    }

    public void sendResetPasswordCode(String email) {
        sendCode(email, SCENE_RESET_PASSWORD, "找回密码验证码");
    }

    private void sendCode(String email, String scene, String subjectSuffix) {
        String normalizedEmail = normalizeEmail(email);
        ensureSendInterval(normalizedEmail, scene);

        String code = String.format("%06d", random.nextInt(1000000));
        MailConfigResponse mailConfig = systemConfigRepository.mailConfig();
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(Math.max(mailConfig.getCodeExpireMinutes(), 1));
        sendMail(normalizedEmail, code, mailConfig, subjectSuffix);
        jdbcTemplate.update(
                "INSERT INTO email_verification_code (email, scene, code_hash, expires_at) VALUES (?, ?, ?, ?)",
                normalizedEmail,
                scene,
                passwordEncoder.encode(code),
                Timestamp.valueOf(expiresAt)
        );
    }

    public void verifyRegisterCode(String email, String code) {
        verifyCode(email, code, SCENE_REGISTER);
    }

    public void verifyBindEmailCode(String email, String code) {
        verifyCode(email, code, SCENE_BIND_EMAIL);
    }

    public void verifyUnbindEmailCode(String email, String code) {
        verifyCode(email, code, SCENE_UNBIND_EMAIL);
    }

    public void verifyResetPasswordCode(String email, String code) {
        verifyCode(email, code, SCENE_RESET_PASSWORD);
    }

    private void verifyCode(String email, String code, String scene) {
        String normalizedEmail = normalizeEmail(email);
        String normalizedCode = code == null ? "" : code.trim();
        List<CodeRecord> records = jdbcTemplate.query(
                "SELECT id, code_hash FROM email_verification_code " +
                        "WHERE email = ? AND scene = ? AND used_at IS NULL AND expires_at > NOW() " +
                        "ORDER BY id DESC LIMIT 1",
                (rs, rowNum) -> new CodeRecord(rs.getLong("id"), rs.getString("code_hash")),
                normalizedEmail,
                scene
        );
        if (records.isEmpty() || !passwordEncoder.matches(normalizedCode, records.get(0).codeHash)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "邮箱验证码错误或已过期");
        }
        jdbcTemplate.update("UPDATE email_verification_code SET used_at = NOW() WHERE id = ?", records.get(0).id);
    }

    public String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private void ensureSendInterval(String email, String scene) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM email_verification_code WHERE email = ? AND scene = ? AND created_at > DATE_SUB(NOW(), INTERVAL ? SECOND)",
                Integer.class,
                email,
                scene,
                SEND_INTERVAL_SECONDS
        );
        if (count != null && count > 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "邮箱验证码发送过于频繁，请稍后再试");
        }
    }

    private void sendMail(String email, String code, MailConfigResponse mailConfig, String subjectSuffix) {
        int expireMinutes = Math.max(mailConfig.getCodeExpireMinutes(), 1);
        MailTemplateResponse template = systemConfigRepository.activeMailTemplate("VERIFY");
        Map<String, String> variables = new HashMap<String, String>();
        variables.put("验证码", code);
        variables.put("code", code);
        variables.put("验证码类型", subjectSuffix);
        variables.put("验证码场景", subjectSuffix.replace("验证码", ""));
        variables.put("有效分钟", String.valueOf(expireMinutes));
        variables.put("发件名称", StringUtils.hasText(mailConfig.getSenderName()) ? mailConfig.getSenderName() : "云羲AI");
        variables.put("senderName", variables.get("发件名称"));
        String subject = template == null
                ? mailConfig.getSenderName() + subjectSuffix
                : renderTemplate(template.getSubject(), variables);
        String html = template == null
                ? buildVerificationMailHtml(code, expireMinutes, mailConfig.getSenderName(), subjectSuffix)
                : renderTemplate(template.getContent(), variables);
        mailDeliveryService.sendHtmlMail(
                email,
                subject,
                "您的云羲AI验证码为：" + code + "\n验证码将在 " + expireMinutes + " 分钟后失效，请勿泄露给他人。",
                html
        );
    }

    private String renderTemplate(String value, Map<String, String> variables) {
        String result = value == null ? "" : value;
        for (Map.Entry<String, String> entry : variables.entrySet()) {
            result = result.replace("{{" + entry.getKey() + "}}", entry.getValue() == null ? "" : entry.getValue());
        }
        return result;
    }

    private String buildVerificationMailHtml(String code, int expireMinutes, String senderName, String subjectSuffix) {
        String brandName = StringUtils.hasText(senderName) ? senderName : "云羲AI";
        String actionName = subjectSuffix.replace("验证码", "");
        return "<!doctype html>" +
                "<html lang=\"zh-CN\">" +
                "<head><meta charset=\"UTF-8\"><meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\"></head>" +
                "<body style=\"margin:0;padding:0;background:#ffffff;color:#111111;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI','PingFang SC','Microsoft YaHei',Arial,sans-serif;\">" +
                "<div style=\"max-width:640px;margin:0 auto;padding:72px 48px 48px;box-sizing:border-box;\">" +
                "<div style=\"font-size:44px;line-height:1.1;font-weight:800;letter-spacing:-.5px;color:#000000;margin:0 0 64px;\">" + escapeHtml(brandName) + "</div>" +
                "<div style=\"font-size:22px;line-height:1.6;color:#222222;margin:0 0 24px;\">输入此临时验证码以继续：</div>" +
                "<div style=\"background:#f3f3f3;border-radius:14px;padding:22px 30px;margin:0 0 42px;width:360px;max-width:100%;box-sizing:border-box;\">" +
                "<span style=\"display:block;font-size:38px;line-height:1.2;font-weight:400;letter-spacing:7px;color:#5f6368;\">" + code + "</span>" +
                "</div>" +
                "<div style=\"font-size:20px;line-height:1.75;color:#2f3437;margin:0 0 78px;\">" +
                "如果并非你本人正在进行" + escapeHtml(actionName) + "，请忽略此电子邮件。验证码将在 " + expireMinutes + " 分钟后失效，请勿泄露给他人。" +
                "</div>" +
                "<div style=\"font-size:20px;line-height:1.7;color:#8a8f94;margin:0 0 58px;\">谨致问候<br><span style=\"display:inline-block;margin-top:6px;font-size:26px;font-weight:500;color:#8a8f94;\">" + escapeHtml(brandName) + "团队</span></div>" +
                "<div style=\"height:1px;background:#e6e6e6;margin:0 0 52px;\"></div>" +
                "<div style=\"font-size:28px;line-height:1.2;font-weight:800;color:#000000;margin:0 0 24px;\">" + escapeHtml(brandName) + "</div>" +
                "<div style=\"font-size:16px;line-height:1.75;color:#8a8f94;\">" +
                "<span style=\"text-decoration:underline;\">验证码邮件</span><br>" +
                "<span style=\"text-decoration:underline;\">帮助中心</span>" +
                "</div>" +
                "</div>" +
                "</body></html>";
    }

    private String escapeHtml(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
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
