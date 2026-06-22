package com.yunxi.one.platform;

import com.yunxi.one.common.api.BusinessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
public class PublicContentService {
    private static final Set<String> PUBLIC_CONFIG_KEYS = Set.of("homeCardAvatarUrl", "homeChatName", "homeChatConversation", "homeChatCharDelay");
    private static final Map<String, ContentMeta> CONTENT_META = Map.of(
            "privacy", new ContentMeta("隐私政策", "privacyPolicyTitle", "privacyPolicy"),
            "terms", new ContentMeta("服务协议", "serviceAgreementTitle", "serviceAgreement"),
            "notice", new ContentMeta("用户须知", "userNoticeTitle", "userNotice"),
            "user-notice", new ContentMeta("用户须知", "userNoticeTitle", "userNotice"),
            "security", new ContentMeta("安全与合规性说明", "securityTitle", "security"),
            "faq", new ContentMeta("常见问题", "faqTitle", "faq"),
            "contact", new ContentMeta("联系我们", "contactTitle", "contact")
    );

    private final JdbcTemplate jdbcTemplate;

    public PublicContentService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public PublicContentView getContent(String type) {
        ContentMeta meta = CONTENT_META.get(type == null ? "" : type.trim().toLowerCase());
        if (meta == null) {
            throw new BusinessException(40481, "内容未找到");
        }
        String title = meta.defaultTitle();
        String content = defaultContent(meta.defaultTitle());
        title = findConfigValue(meta.titleConfigKey()).filter(value -> !value.isBlank()).orElse(title);
        content = findConfigValue(meta.contentConfigKey()).filter(value -> !value.isBlank()).orElse(content);
        return new PublicContentView(title, content, OffsetDateTime.now());
    }

    public String getConfigValue(String configKey) {
        if (!PUBLIC_CONFIG_KEYS.contains(configKey)) {
            throw new BusinessException(40481, "公开配置不存在");
        }
        return findConfigValue(configKey).orElse("");
    }

    public CustomerServiceView getCustomerService() {
        return new CustomerServiceView(
                findConfigValue("customerServiceTitle").filter(v -> !v.isBlank()).orElse("联系客服"),
                findConfigValue("customerServiceDesc").filter(v -> !v.isBlank()).orElse("如有问题请联系客服获取帮助。"),
                findConfigValue("customerServiceQrcode").orElse(""),
                findConfigValue("customerServiceWechat").orElse(""),
                findConfigValue("customerServicePhone").orElse(""),
                findConfigValue("customerServiceEmail").orElse("")
        );
    }

    private Optional<String> findConfigValue(String configKey) {
        return jdbcTemplate.query("""
                        SELECT config_value FROM platform_config
                        WHERE group_key = 'content' AND config_key = ?
                        LIMIT 1
                        """, (rs, rowNum) -> rs.getString("config_value"), configKey)
                .stream()
                .findFirst();
    }

    private static String defaultContent(String title) {
        return title + "\n\n内容正在配置中，请稍后再查看。";
    }

    private record ContentMeta(String defaultTitle, String titleConfigKey, String contentConfigKey) {
    }
}
