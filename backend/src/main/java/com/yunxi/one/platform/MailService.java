package com.yunxi.one.platform;

import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String SEPARATOR = "━━━━━━━━━━━━━━━━━━━━";

    private final AdminPlatformConfigService configService;

    // 缓存的邮件发送器，配置变更时刷新
    private final AtomicReference<JavaMailSender> cachedSender = new AtomicReference<>();
    private volatile String senderConfigHash = "";

    // 每类告警的冷却时间追踪
    private final ConcurrentHashMap<String, AtomicLong> cooldownMap = new ConcurrentHashMap<>();
    // 故障状态追踪（用于恢复通知）
    private final ConcurrentHashMap<String, Boolean> failureState = new ConcurrentHashMap<>();

    private final ExecutorService alertExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "mail-alert");
        t.setDaemon(true);
        return t;
    });

    public MailService(AdminPlatformConfigService configService) {
        this.configService = configService;
    }

    // ─── Public API ──────────────────────────────────────────

    /** AI 服务异常告警 */
    public void sendAiAlert(String userId, String roleId, String roleName,
                            String phone, String messageId, String errorDetail,
                            String modelPoolStatus, int availableModels, int totalModels) {
        if (!isTypeEnabled("ai")) return;
        if (isInCooldown("ai", "aiCooldownMinutes", 5)) return;

        String body = buildRichBody("AI 模型调用失败", Map.of(
                "👤 用户", maskPhone(phone) + " (ID: " + userId + ")",
                "🎭 角色", (roleName != null ? roleName : roleId) + " (key: " + roleId + ")",
                "📊 模型池", modelPoolStatus + "\n  可用模型: " + availableModels + "/" + totalModels,
                "❌ 错误", errorDetail,
                "📋 消息ID", messageId
        ));

        markFailure("ai");
        doSend("AI 模型调用失败 - " + classifyError(errorDetail), body, 2);
    }

    /** AI 服务恢复通知 */
    public void sendAiRecovery(String recoveredModel, int attempt) {
        if (!isTypeEnabled("aiRecovery")) return;
        if (!wasInFailure("ai")) return;
        failureState.remove("ai");

        String body = buildRichBody("AI 服务已恢复", Map.of(
                "✅ 恢复模型", recoveredModel,
                "🔄 尝试次数", "第 " + attempt + " 个模型成功"
        ));
        body += "\n" + SEPARATOR + "\n服务已恢复正常，无需处理";

        doSend("AI 服务已恢复 ✅", body, 0);
    }

    /** 支付异常告警 */
    public void sendPaymentAlert(String channel, String outTradeNo, String reason, String detail) {
        if (!isTypeEnabled("payment")) return;
        if (isInCooldown("payment", "paymentCooldownMinutes", 5)) return;

        String body = buildRichBody("支付回调异常", Map.of(
                "💳 支付渠道", channel,
                "📦 订单号", outTradeNo != null ? outTradeNo : "-",
                "❌ 原因", reason,
                "📋 详情", detail != null ? detail : "-"
        ));

        doSend("支付回调异常 - " + channel, body, 2);
    }

    /** 数据库连接异常告警 */
    public void sendDbAlert(String errorDetail) {
        if (!isTypeEnabled("db")) return;
        if (isInCooldown("db", "dbCooldownMinutes", 5)) return;

        String body = buildRichBody("数据库连接异常", Map.of(
                "❌ 错误", errorDetail
        ));
        body += "\n" + SEPARATOR + "\n请立即检查数据库服务状态";

        markFailure("db");
        doSend("数据库连接异常 ⚠️", body, 2);
    }

    /** 数据库恢复通知 */
    public void sendDbRecovery() {
        if (!isTypeEnabled("dbRecovery")) return;
        if (!wasInFailure("db")) return;
        failureState.remove("db");

        String body = buildRichBody("数据库已恢复", Map.of());
        body += "\n" + SEPARATOR + "\n✅ 数据库连接已恢复正常";

        doSend("数据库已恢复 ✅", body, 0);
    }

    /** 用户激增告警 */
    public void sendUserSpikeAlert(int count, int minutes) {
        if (!isTypeEnabled("userSpike")) return;
        if (isInCooldown("userSpike", "userSpikeCooldownMinutes", 30)) return;

        String body = buildRichBody("用户注册激增", Map.of(
                "📈 统计", "最近 " + minutes + " 分钟内新增注册: " + count + " 人"
        ));
        body += "\n" + SEPARATOR + "\n请关注是否有异常注册行为";

        doSend("用户注册激增提醒 (" + minutes + "分钟+" + count + "人)", body, 1);
    }

    /** 每日汇总 */
    public void sendDailySummary(String summaryBody) {
        if (!isAlertEnabled()) return;

        String body = String.join("\n",
                SEPARATOR,
                "📊 " + configService.findConfigValue("mail", "fromName").orElse("平台") + " 每日运行报告",
                "📅 " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")),
                "🌐 环境: " + getEnvironment(),
                SEPARATOR,
                "",
                summaryBody,
                "",
                SEPARATOR
        );

        doSend("每日运行报告 - " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("MM/dd")), body, 0);
    }

    /** 同步测试发送，返回 null 表示成功，返回错误信息表示失败 */
    public String testSendSync() {
        String alertEmail = getAlertEmails();
        if (alertEmail.isBlank()) return "未配置告警邮箱";

        JavaMailSender sender = getOrCreateSender();
        if (sender == null) return "邮件配置不完整（缺少SMTP地址、账号或授权码）";

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            String fromName = configService.findConfigValue("mail", "fromName").orElse("云夕AI");
            String username = configService.findConfigValue("mail", "username").orElse("");
            message.setFrom(fromName + " <" + username + ">");
            message.setTo(alertEmail.split(","));
            message.setSubject("[" + fromName + "] 测试邮件");
            message.setText("这是一封测试邮件。\n\n发送时间: " + LocalDateTime.now().format(DT_FMT)
                    + "\n环境: " + getEnvironment() + "\n\n如果您收到此邮件，说明邮件配置正确。");
            sender.send(message);
            return null; // 成功
        } catch (Exception e) {
            log.warn("Test send failed: {}", e.getMessage());
            return e.getMessage();
        }
    }

    // ─── Internal ──────────────────────────────────────────

    private boolean isAlertEnabled() {
        return configService.findConfigValue("mail", "alertEnabled")
                .map(v -> "true".equalsIgnoreCase(v)).orElse(true);
    }

    /** 检查某类告警是否启用（独立开关，默认开启） */
    private boolean isTypeEnabled(String type) {
        if (!isAlertEnabled()) return false;
        return configService.findConfigValue("mail", "alert_" + type + "_enabled")
                .map(v -> "true".equalsIgnoreCase(v)).orElse(true);
    }

    /** 检查冷却，type=冷却key, configKey=配置key, defaultMinutes=默认分钟 */
    private boolean isInCooldown(String type, String configKey, int defaultMinutes) {
        long now = System.currentTimeMillis();
        long cooldownMs = getConfigInt(configKey, defaultMinutes) * 60L * 1000;
        AtomicLong last = cooldownMap.computeIfAbsent(type, k -> new AtomicLong(0));
        if (now - last.get() < cooldownMs) return true;
        last.set(now);
        return false;
    }

    private int getConfigInt(String configKey, int defaultValue) {
        return configService.findConfigValue("mail", configKey)
                .map(v -> { try { return Integer.parseInt(v); } catch (NumberFormatException e) { return defaultValue; } })
                .orElse(defaultValue);
    }

    private void markFailure(String type) { failureState.put(type, true); }
    private boolean wasInFailure(String type) { return failureState.containsKey(type); }

    private String getAlertEmails() {
        return configService.findConfigValue("mail", "alertEmail").orElse("");
    }

    /** 构建富内容邮件体 */
    private String buildRichBody(String title, Map<String, String> fields) {
        StringBuilder sb = new StringBuilder();
        sb.append(SEPARATOR).append("\n");
        sb.append("⏰ 时间: ").append(LocalDateTime.now().format(DT_FMT)).append("\n");
        sb.append("🏷️ 类型: ").append(title).append("\n");
        sb.append("🌐 环境: ").append(getEnvironment()).append("\n");
        sb.append(SEPARATOR);
        for (var entry : fields.entrySet()) {
            sb.append("\n\n").append(entry.getKey()).append(": ").append(entry.getValue());
        }
        return sb.toString();
    }

    private String getEnvironment() {
        String addr = System.getProperty("server.address", "127.0.0.1");
        if ("0.0.0.0".equals(addr)) addr = "0.0.0.0 (all interfaces)";
        return addr.startsWith("127.") ? "本地环境 (" + addr + ")" : "生产环境 (" + addr + ")";
    }

    private String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) return "***";
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }

    private String classifyError(String error) {
        if (error == null) return "未知错误";
        if (error.contains("timeout") || error.contains("Timeout")) return "连接超时";
        if (error.contains("503") || error.contains("502") || error.contains("500")) return "服务端错误";
        if (error.contains("所有模型")) return "所有模型不可用";
        if (error.contains("network") || error.contains("connect")) return "网络异常";
        return "调用失败";
    }

    /** 异步发送，带重试 */
    private void doSend(String subject, String body, int maxRetries) {
        try {
            String alertEmail = getAlertEmails();
            if (alertEmail.isBlank()) return;

            JavaMailSender initialSender = getOrCreateSender();
            if (initialSender == null) {
                log.warn("Cannot send alert: mail config incomplete");
                return;
            }

            SimpleMailMessage message = new SimpleMailMessage();
            String fromName = configService.findConfigValue("mail", "fromName").orElse("云夕AI");
            String username = configService.findConfigValue("mail", "username").orElse("");
            message.setFrom(fromName + " <" + username + ">");
            message.setTo(alertEmail.split(","));
            message.setSubject("[" + fromName + "告警] " + subject);
            message.setText(body);

            alertExecutor.submit(() -> {
                JavaMailSender currentSender = initialSender;
                for (int attempt = 0; attempt <= maxRetries; attempt++) {
                    try {
                        currentSender.send(message);
                        log.info("Alert email sent to {}: {}", alertEmail, subject);
                        return;
                    } catch (Exception e) {
                        log.warn("Send attempt {}/{} failed: {}", attempt + 1, maxRetries + 1, e.getMessage());
                        if (attempt < maxRetries) {
                            try { Thread.sleep(3000); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); return; }
                            JavaMailSender refreshed = getOrCreateSender();
                            if (refreshed != null) currentSender = refreshed;
                        }
                    }
                }
                log.error("All {} attempts to send alert failed: {}", maxRetries + 1, subject);
            });
        } catch (Exception e) {
            log.warn("Failed to prepare alert email: {}", e.getMessage());
        }
    }

    /** 缓存的 JavaMailSender，配置变更时自动刷新 */
    private JavaMailSender getOrCreateSender() {
        String host = configService.findConfigValue("mail", "host").orElse("");
        String port = configService.findConfigValue("mail", "port").orElse("465");
        String username = configService.findConfigValue("mail", "username").orElse("");
        String password = configService.findConfigValue("mail", "password").orElse("");
        String ssl = configService.findConfigValue("mail", "sslEnabled").orElse("true");

        if (host.isBlank() || username.isBlank() || password.isBlank()) return null;

        String hash = host + ":" + port + ":" + username + ":" + password + ":" + ssl;
        if (!hash.equals(senderConfigHash) || cachedSender.get() == null) {
            JavaMailSenderImpl sender = new JavaMailSenderImpl();
            sender.setHost(host);
            sender.setPort(Integer.parseInt(port));
            sender.setUsername(username);
            sender.setPassword(password);

            Properties props = sender.getJavaMailProperties();
            props.put("mail.transport.protocol", "smtp");
            props.put("mail.smtp.auth", "true");
            if ("true".equalsIgnoreCase(ssl)) {
                props.put("mail.smtp.ssl.enable", "true");
                props.put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory");
                props.put("mail.smtp.socketFactory.port", port);
            }
            props.put("mail.smtp.connectiontimeout", "10000");
            props.put("mail.smtp.timeout", "10000");

            cachedSender.set(sender);
            senderConfigHash = hash;
            log.info("MailSender refreshed: {}:{}", host, port);
        }
        return cachedSender.get();
    }
}
