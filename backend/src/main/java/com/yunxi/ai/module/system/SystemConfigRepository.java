package com.yunxi.ai.module.system;

import com.yunxi.ai.module.generation.dto.PageResponse;
import com.yunxi.ai.module.system.dto.AnnouncementResponse;
import com.yunxi.ai.module.system.dto.AnnouncementSaveRequest;
import com.yunxi.ai.module.system.dto.ArticleChannelResponse;
import com.yunxi.ai.module.system.dto.ArticleChannelSaveRequest;
import com.yunxi.ai.module.system.dto.ContentPageResponse;
import com.yunxi.ai.module.system.dto.CustomerServiceConfigResponse;
import com.yunxi.ai.module.system.dto.FeedbackResponse;
import com.yunxi.ai.module.system.dto.FeedbackSubmitRequest;
import com.yunxi.ai.module.system.dto.MailConfigResponse;
import com.yunxi.ai.module.system.dto.MailConfigSaveRequest;
import com.yunxi.ai.module.system.dto.MailTemplateResponse;
import com.yunxi.ai.module.system.dto.SmsConfigResponse;
import com.yunxi.ai.module.system.dto.SmsConfigSaveRequest;
import com.yunxi.ai.module.system.dto.TutorialArticleResponse;
import com.yunxi.ai.module.system.dto.TutorialArticleSaveRequest;
import com.yunxi.ai.module.system.dto.TutorialCategoryResponse;
import com.yunxi.ai.module.system.dto.TutorialCategorySaveRequest;
import com.yunxi.ai.module.system.dto.UiIconConfigResponse;
import com.yunxi.ai.module.system.dto.UiIconConfigSaveRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class SystemConfigRepository {

    private static final String QR_KEY = "customer_service_qr_url";
    private static final String TIME_KEY = "customer_service_time";
    private static final String TIP_KEY = "customer_service_tip";
    private static final String FREE_TRIAL_GENERATE_COUNT_KEY = "free_trial_generate_count";
    private static final String MAIL_HOST_KEY = "mail_host";
    private static final String MAIL_PORT_KEY = "mail_port";
    private static final String MAIL_USERNAME_KEY = "mail_username";
    private static final String MAIL_PASSWORD_KEY = "mail_password";
    private static final String MAIL_FROM_KEY = "mail_from";
    private static final String MAIL_SENDER_NAME_KEY = "mail_sender_name";
    private static final String MAIL_SMTP_AUTH_KEY = "mail_smtp_auth";
    private static final String MAIL_STARTTLS_ENABLE_KEY = "mail_starttls_enable";
    private static final String MAIL_SSL_ENABLE_KEY = "mail_ssl_enable";
    private static final String MAIL_CODE_EXPIRE_MINUTES_KEY = "mail_code_expire_minutes";
    private static final String SMS_ENABLED_KEY = "sms_enabled";
    private static final String SMS_PROVIDER_KEY = "sms_provider";
    private static final String SMS_ENDPOINT_KEY = "sms_endpoint";
    private static final String SMS_ACCESS_KEY_ID_KEY = "sms_access_key_id";
    private static final String SMS_ACCESS_KEY_SECRET_KEY = "sms_access_key_secret";
    private static final String SMS_SIGN_NAME_KEY = "sms_sign_name";
    private static final String SMS_TEMPLATE_CODE_KEY = "sms_template_code";
    private static final String SMS_LOGIN_TEMPLATE_CODE_KEY = "sms_login_template_code";
    private static final String SMS_CHANGE_MOBILE_TEMPLATE_CODE_KEY = "sms_change_mobile_template_code";
    private static final String SMS_RESET_PASSWORD_TEMPLATE_CODE_KEY = "sms_reset_password_template_code";
    private static final String SMS_BIND_MOBILE_TEMPLATE_CODE_KEY = "sms_bind_mobile_template_code";
    private static final String SMS_VERIFY_MOBILE_TEMPLATE_CODE_KEY = "sms_verify_mobile_template_code";
    private static final String SMS_CODE_EXPIRE_MINUTES_KEY = "sms_code_expire_minutes";
    private static final String CUSTOM_MAIL_SUBJECT_KEY = "custom_mail_subject";
    private static final String CUSTOM_MAIL_CONTENT_KEY = "custom_mail_content";
    private static final String LOGIN_LOGO_URL_KEY = "login_logo_url";
    private static final String PASSWORD_LOGIN_ENABLED_KEY = "password_login_enabled";
    private static final String MOBILE_LOGIN_ENABLED_KEY = "mobile_login_enabled";
    private static final String WECHAT_LOGIN_ENABLED_KEY = "wechat_login_enabled";
    private static final String WECHAT_LOGIN_ICON_KEY = "wechat_login_icon";
    private static final String ACCOUNT_LOGIN_ICON_KEY = "account_login_icon";
    private static final String MOBILE_LOGIN_ICON_KEY = "mobile_login_icon";
    private static final String TAB_HOME_ICON_KEY = "tab_home_icon";
    private static final String TAB_TEMPLATE_ICON_KEY = "tab_template_icon";
    private static final String TAB_HISTORY_ICON_KEY = "tab_history_icon";
    private static final String TAB_PROFILE_ICON_KEY = "tab_profile_icon";
    private static final String GENERATE_LOADING_ICON_KEY = "generate_loading_icon";
    private static final String WECHAT_PAY_ICON_KEY = "wechat_pay_icon";
    private static final String ALIPAY_ICON_KEY = "alipay_icon";
    private static final String COPY_ICON_KEY = "copy_icon";
    private static final String MEMBER_PROMO_ICON_KEY = "member_promo_icon";
    private static final String AGENT_PROMO_ICON_KEY = "agent_promo_icon";
    private static final String AGENT_REWARD_ORDER_ICON_KEY = "agent_reward_order_icon";
    private static final String AGENT_INCOME_ICON_KEY = "agent_income_icon";
    private static final String AGENT_CUSTOMERS_ICON_KEY = "agent_customers_icon";
    private static final String AGENT_INVITE_ICON_KEY = "agent_invite_icon";
    private static final String HOME_HERO_IMAGE_KEY = "home_hero_image";
    private static final String HOME_ARTICLE_CARD_ENABLED_KEY = "home_article_card_enabled";
    private static final String HOME_LINK_CARD_ENABLED_KEY = "home_link_card_enabled";
    private static final String HOME_COPY_CARD_ENABLED_KEY = "home_copy_card_enabled";
    private static final String HOME_ARTICLE_CARD_IMAGE_KEY = "home_article_card_image";
    private static final String HOME_LINK_CARD_IMAGE_KEY = "home_link_card_image";
    private static final String HOME_COPY_CARD_IMAGE_KEY = "home_copy_card_image";

    private final JdbcTemplate jdbcTemplate;

    public SystemConfigRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public ContentPageResponse findContent(String code) {
        List<ContentPageResponse> list = jdbcTemplate.query(
                "SELECT code, title, content FROM app_content WHERE code = ? LIMIT 1",
                (rs, rowNum) -> new ContentPageResponse(
                        rs.getString("code"),
                        rs.getString("title"),
                        rs.getString("content")
                ),
                code
        );
        return list.isEmpty() ? null : list.get(0);
    }

    public void saveContent(String code, String title, String content) {
        jdbcTemplate.update(
                "INSERT INTO app_content (code, title, content, updated_at) VALUES (?, ?, ?, NOW()) " +
                        "ON DUPLICATE KEY UPDATE title = VALUES(title), content = VALUES(content), updated_at = NOW()",
                code,
                title,
                content
        );
    }

    public CustomerServiceConfigResponse customerServiceConfig() {
        CustomerServiceConfigResponse response = new CustomerServiceConfigResponse();
        response.setQrUrl(config(QR_KEY));
        response.setServiceTime(config(TIME_KEY));
        response.setTip(config(TIP_KEY));
        return response;
    }

    public void saveCustomerServiceConfig(String qrUrl, String serviceTime, String tip) {
        saveConfig(QR_KEY, qrUrl);
        saveConfig(TIME_KEY, serviceTime);
        saveConfig(TIP_KEY, tip);
    }

    public MailConfigResponse mailConfig() {
        MailConfigResponse response = new MailConfigResponse();
        response.setHost(configOrEnv(MAIL_HOST_KEY, "MAIL_HOST"));
        response.setPort(intConfigOrEnv(MAIL_PORT_KEY, "MAIL_PORT", 465));
        response.setUsername(configOrEnv(MAIL_USERNAME_KEY, "MAIL_USERNAME"));
        response.setFromAddress(configOrEnv(MAIL_FROM_KEY, "MAIL_FROM"));
        response.setSenderName(stringOrDefault(configOrEnv(MAIL_SENDER_NAME_KEY, "MAIL_SENDER_NAME"), "云羲AI"));
        response.setSmtpAuth(booleanConfigOrEnv(MAIL_SMTP_AUTH_KEY, "MAIL_SMTP_AUTH", true));
        response.setStarttlsEnable(booleanConfigOrEnv(MAIL_STARTTLS_ENABLE_KEY, "MAIL_SMTP_STARTTLS_ENABLE", false));
        response.setSslEnable(booleanConfigOrEnv(MAIL_SSL_ENABLE_KEY, "MAIL_SMTP_SSL_ENABLE", true));
        response.setCodeExpireMinutes(intConfigOrEnv(MAIL_CODE_EXPIRE_MINUTES_KEY, "MAIL_CODE_EXPIRE_MINUTES", 10));
        response.setPasswordConfigured(StringUtils.hasText(mailPassword()));
        return response;
    }

    public String mailPassword() {
        String dbValue = config(MAIL_PASSWORD_KEY);
        return StringUtils.hasText(dbValue) ? dbValue : env("MAIL_PASSWORD");
    }

    public void saveMailConfig(MailConfigSaveRequest request) {
        saveConfig(MAIL_HOST_KEY, request.getHost());
        saveConfig(MAIL_PORT_KEY, String.valueOf(request.getPort() == null ? 465 : request.getPort()));
        saveConfig(MAIL_USERNAME_KEY, request.getUsername());
        if (StringUtils.hasText(request.getPassword())) {
            saveConfig(MAIL_PASSWORD_KEY, request.getPassword());
        }
        saveConfig(MAIL_FROM_KEY, request.getFromAddress());
        saveConfig(MAIL_SENDER_NAME_KEY, request.getSenderName());
        saveConfig(MAIL_SMTP_AUTH_KEY, String.valueOf(request.getSmtpAuth() != null && request.getSmtpAuth() == 1 ? 1 : 0));
        saveConfig(MAIL_STARTTLS_ENABLE_KEY, String.valueOf(request.getStarttlsEnable() != null && request.getStarttlsEnable() == 1 ? 1 : 0));
        saveConfig(MAIL_SSL_ENABLE_KEY, String.valueOf(request.getSslEnable() != null && request.getSslEnable() == 1 ? 1 : 0));
        saveConfig(MAIL_CODE_EXPIRE_MINUTES_KEY, String.valueOf(request.getCodeExpireMinutes() == null ? 10 : request.getCodeExpireMinutes()));
    }

    public SmsConfigResponse smsConfig() {
        SmsConfigResponse response = new SmsConfigResponse();
        response.setEnabled(booleanConfigOrEnv(SMS_ENABLED_KEY, "SMS_ENABLED", false));
        response.setProvider(configOrEnv(SMS_PROVIDER_KEY, "SMS_PROVIDER"));
        response.setEndpoint(configOrEnv(SMS_ENDPOINT_KEY, "SMS_ENDPOINT"));
        response.setAccessKeyId(trimToEmpty(configOrEnv(SMS_ACCESS_KEY_ID_KEY, "SMS_ACCESS_KEY_ID")));
        response.setAccessKeySecretConfigured(StringUtils.hasText(smsAccessKeySecret()));
        response.setSignName(stringOrDefault(configOrEnv(SMS_SIGN_NAME_KEY, "SMS_SIGN_NAME"), "云羲AI"));
        response.setTemplateCode(configOrEnv(SMS_TEMPLATE_CODE_KEY, "SMS_TEMPLATE_CODE"));
        response.setLoginTemplateCode(templateCode(SMS_LOGIN_TEMPLATE_CODE_KEY, "SMS_LOGIN_TEMPLATE_CODE", "100001"));
        response.setChangeMobileTemplateCode(templateCode(SMS_CHANGE_MOBILE_TEMPLATE_CODE_KEY, "SMS_CHANGE_MOBILE_TEMPLATE_CODE", "100002"));
        response.setResetPasswordTemplateCode(templateCode(SMS_RESET_PASSWORD_TEMPLATE_CODE_KEY, "SMS_RESET_PASSWORD_TEMPLATE_CODE", "100003"));
        response.setBindMobileTemplateCode(templateCode(SMS_BIND_MOBILE_TEMPLATE_CODE_KEY, "SMS_BIND_MOBILE_TEMPLATE_CODE", "100004"));
        response.setVerifyMobileTemplateCode(templateCode(SMS_VERIFY_MOBILE_TEMPLATE_CODE_KEY, "SMS_VERIFY_MOBILE_TEMPLATE_CODE", "100005"));
        response.setCodeExpireMinutes(intConfigOrEnv(SMS_CODE_EXPIRE_MINUTES_KEY, "SMS_CODE_EXPIRE_MINUTES", 10));
        return response;
    }

    public SmsConfigResponse smsConfig(String scene) {
        SmsConfigResponse response = smsConfig();
        response.setTemplateCode(templateCodeForScene(scene, response));
        return response;
    }

    public String smsAccessKeySecret() {
        String dbValue = config(SMS_ACCESS_KEY_SECRET_KEY);
        return StringUtils.hasText(dbValue) ? dbValue.trim() : env("SMS_ACCESS_KEY_SECRET");
    }

    public void saveSmsConfig(SmsConfigSaveRequest request) {
        saveConfig(SMS_ENABLED_KEY, request.getEnabled() != null && request.getEnabled() == 1 ? "1" : "0");
        saveConfig(SMS_PROVIDER_KEY, request.getProvider());
        saveConfig(SMS_ENDPOINT_KEY, request.getEndpoint());
        saveConfig(SMS_ACCESS_KEY_ID_KEY, request.getAccessKeyId());
        if (StringUtils.hasText(request.getAccessKeySecret())) {
            saveConfig(SMS_ACCESS_KEY_SECRET_KEY, request.getAccessKeySecret());
        }
        saveConfig(SMS_SIGN_NAME_KEY, request.getSignName());
        saveConfig(SMS_TEMPLATE_CODE_KEY, request.getTemplateCode());
        saveConfig(SMS_LOGIN_TEMPLATE_CODE_KEY, request.getLoginTemplateCode());
        saveConfig(SMS_CHANGE_MOBILE_TEMPLATE_CODE_KEY, request.getChangeMobileTemplateCode());
        saveConfig(SMS_RESET_PASSWORD_TEMPLATE_CODE_KEY, request.getResetPasswordTemplateCode());
        saveConfig(SMS_BIND_MOBILE_TEMPLATE_CODE_KEY, request.getBindMobileTemplateCode());
        saveConfig(SMS_VERIFY_MOBILE_TEMPLATE_CODE_KEY, request.getVerifyMobileTemplateCode());
        saveConfig(SMS_CODE_EXPIRE_MINUTES_KEY, String.valueOf(request.getCodeExpireMinutes() == null ? 10 : request.getCodeExpireMinutes()));
    }

    public String customMailSubject() {
        return stringOrDefault(config(CUSTOM_MAIL_SUBJECT_KEY), "云羲AI通知");
    }

    public String customMailContent() {
        return stringOrDefault(config(CUSTOM_MAIL_CONTENT_KEY),
                "<p>您好，{{用户名}}：</p><p>这里是云羲AI给您的通知内容。</p>");
    }

    public void saveCustomMailTemplate(String subject, String content) {
        saveConfig(CUSTOM_MAIL_SUBJECT_KEY, subject);
        saveConfig(CUSTOM_MAIL_CONTENT_KEY, content);
    }

    public List<MailTemplateResponse> mailTemplates(String templateType) {
        return jdbcTemplate.query(
                "SELECT id, name, template_type, subject, content, enabled FROM mail_template WHERE template_type = ? ORDER BY enabled DESC, id DESC",
                (rs, rowNum) -> mapMailTemplate(rs),
                templateType
        );
    }

    public MailTemplateResponse activeMailTemplate(String templateType) {
        List<MailTemplateResponse> templates = jdbcTemplate.query(
                "SELECT id, name, template_type, subject, content, enabled FROM mail_template WHERE template_type = ? AND enabled = 1 ORDER BY id DESC LIMIT 1",
                (rs, rowNum) -> mapMailTemplate(rs),
                templateType
        );
        return templates.isEmpty() ? null : templates.get(0);
    }

    public MailTemplateResponse findMailTemplate(Long id) {
        List<MailTemplateResponse> templates = jdbcTemplate.query(
                "SELECT id, name, template_type, subject, content, enabled FROM mail_template WHERE id = ? LIMIT 1",
                (rs, rowNum) -> mapMailTemplate(rs),
                id
        );
        return templates.isEmpty() ? null : templates.get(0);
    }

    public Long createMailTemplate(String name, String templateType, String subject, String content) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO mail_template (name, template_type, subject, content, enabled) VALUES (?, ?, ?, ?, 0)",
                    Statement.RETURN_GENERATED_KEYS
            );
            statement.setString(1, name);
            statement.setString(2, templateType);
            statement.setString(3, subject);
            statement.setString(4, content);
            return statement;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    public void updateMailTemplate(Long id, String name, String subject, String content) {
        jdbcTemplate.update(
                "UPDATE mail_template SET name = ?, subject = ?, content = ?, updated_at = NOW() WHERE id = ?",
                name,
                subject,
                content,
                id
        );
    }

    public void activateMailTemplate(Long id, String templateType) {
        jdbcTemplate.update("UPDATE mail_template SET enabled = 0, updated_at = NOW() WHERE template_type = ?", templateType);
        jdbcTemplate.update("UPDATE mail_template SET enabled = 1, updated_at = NOW() WHERE id = ?", id);
    }

    public void deleteMailTemplate(Long id) {
        jdbcTemplate.update("DELETE FROM mail_template WHERE id = ?", id);
    }

    public List<MailRecipient> mailRecipients(String targetType) {
        String sql = "SELECT username, email FROM sys_user WHERE email IS NOT NULL AND email <> ''";
        if ("MEMBER".equals(targetType)) {
            sql += " AND member_level IS NOT NULL AND member_level <> '' AND member_level <> 'FREE' " +
                    "AND (member_expire_time IS NULL OR member_expire_time > NOW())";
        } else if ("NON_MEMBER".equals(targetType)) {
            sql += " AND (member_level IS NULL OR member_level = '' OR member_level = 'FREE' " +
                    "OR (member_expire_time IS NOT NULL AND member_expire_time <= NOW()))";
        }
        sql += " ORDER BY id ASC";
        return jdbcTemplate.query(sql, (rs, rowNum) -> new MailRecipient(rs.getString("username"), rs.getString("email")));
    }

    private MailTemplateResponse mapMailTemplate(java.sql.ResultSet rs) throws java.sql.SQLException {
        MailTemplateResponse item = new MailTemplateResponse();
        item.setId(rs.getLong("id"));
        item.setName(rs.getString("name"));
        item.setTemplateType(rs.getString("template_type"));
        item.setSubject(rs.getString("subject"));
        item.setContent(rs.getString("content"));
        item.setEnabled(rs.getInt("enabled"));
        return item;
    }

    public UiIconConfigResponse uiIconConfig() {
        Map<String, String> profileIcons = profileMenuIcons(Arrays.asList("CUSTOMER_SERVICE", "SETTINGS", "FEEDBACK"));
        Map<String, String> configs = configs(Arrays.asList(
                LOGIN_LOGO_URL_KEY,
                PASSWORD_LOGIN_ENABLED_KEY,
                MOBILE_LOGIN_ENABLED_KEY,
                WECHAT_LOGIN_ENABLED_KEY,
                WECHAT_LOGIN_ICON_KEY,
                ACCOUNT_LOGIN_ICON_KEY,
                MOBILE_LOGIN_ICON_KEY,
                TAB_HOME_ICON_KEY,
                TAB_TEMPLATE_ICON_KEY,
                TAB_HISTORY_ICON_KEY,
                TAB_PROFILE_ICON_KEY,
                GENERATE_LOADING_ICON_KEY,
                WECHAT_PAY_ICON_KEY,
                ALIPAY_ICON_KEY,
                COPY_ICON_KEY,
                MEMBER_PROMO_ICON_KEY,
                AGENT_PROMO_ICON_KEY,
                AGENT_REWARD_ORDER_ICON_KEY,
                AGENT_INCOME_ICON_KEY,
                AGENT_CUSTOMERS_ICON_KEY,
                AGENT_INVITE_ICON_KEY,
                HOME_HERO_IMAGE_KEY,
                HOME_ARTICLE_CARD_ENABLED_KEY,
                HOME_LINK_CARD_ENABLED_KEY,
                HOME_COPY_CARD_ENABLED_KEY,
                HOME_ARTICLE_CARD_IMAGE_KEY,
                HOME_LINK_CARD_IMAGE_KEY,
                HOME_COPY_CARD_IMAGE_KEY
        ));
        UiIconConfigResponse response = new UiIconConfigResponse();
        response.setCustomerServiceIcon(value(profileIcons, "CUSTOMER_SERVICE"));
        response.setSettingsIcon(value(profileIcons, "SETTINGS"));
        response.setFeedbackIcon(value(profileIcons, "FEEDBACK"));
        response.setLoginLogoUrl(value(configs, LOGIN_LOGO_URL_KEY));
        response.setPasswordLoginEnabled(booleanValue(configs, PASSWORD_LOGIN_ENABLED_KEY, true));
        response.setMobileLoginEnabled(booleanValue(configs, MOBILE_LOGIN_ENABLED_KEY, true));
        response.setWechatLoginEnabled(booleanValue(configs, WECHAT_LOGIN_ENABLED_KEY, true));
        response.setWechatLoginIcon(value(configs, WECHAT_LOGIN_ICON_KEY));
        response.setAccountLoginIcon(value(configs, ACCOUNT_LOGIN_ICON_KEY));
        response.setMobileLoginIcon(value(configs, MOBILE_LOGIN_ICON_KEY));
        response.setTabHomeIcon(value(configs, TAB_HOME_ICON_KEY));
        response.setTabTemplateIcon(value(configs, TAB_TEMPLATE_ICON_KEY));
        response.setTabHistoryIcon(value(configs, TAB_HISTORY_ICON_KEY));
        response.setTabProfileIcon(value(configs, TAB_PROFILE_ICON_KEY));
        response.setGenerateLoadingIcon(value(configs, GENERATE_LOADING_ICON_KEY));
        response.setWechatPayIcon(value(configs, WECHAT_PAY_ICON_KEY));
        response.setAlipayIcon(value(configs, ALIPAY_ICON_KEY));
        response.setCopyIcon(value(configs, COPY_ICON_KEY));
        response.setMemberPromoIcon(value(configs, MEMBER_PROMO_ICON_KEY));
        response.setAgentPromoIcon(value(configs, AGENT_PROMO_ICON_KEY));
        response.setAgentRewardOrderIcon(value(configs, AGENT_REWARD_ORDER_ICON_KEY));
        response.setAgentIncomeIcon(value(configs, AGENT_INCOME_ICON_KEY));
        response.setAgentCustomersIcon(value(configs, AGENT_CUSTOMERS_ICON_KEY));
        response.setAgentInviteIcon(value(configs, AGENT_INVITE_ICON_KEY));
        response.setHomeHeroImage(value(configs, HOME_HERO_IMAGE_KEY));
        response.setHomeArticleCardEnabled(booleanValue(configs, HOME_ARTICLE_CARD_ENABLED_KEY, true));
        response.setHomeLinkCardEnabled(booleanValue(configs, HOME_LINK_CARD_ENABLED_KEY, true));
        response.setHomeCopyCardEnabled(booleanValue(configs, HOME_COPY_CARD_ENABLED_KEY, true));
        response.setHomeArticleCardImage(value(configs, HOME_ARTICLE_CARD_IMAGE_KEY));
        response.setHomeLinkCardImage(value(configs, HOME_LINK_CARD_IMAGE_KEY));
        response.setHomeCopyCardImage(value(configs, HOME_COPY_CARD_IMAGE_KEY));
        return response;
    }

    public void saveUiIconConfig(UiIconConfigSaveRequest request) {
        saveProfileMenuIcon("CUSTOMER_SERVICE", "联系客服", "/customer-service", request.getCustomerServiceIcon(), 10);
        saveProfileMenuIcon("SETTINGS", "个人设置", "/settings", request.getSettingsIcon(), 20);
        saveProfileMenuIcon("FEEDBACK", "意见反馈", "/feedback", request.getFeedbackIcon(), 30);
        saveConfig(LOGIN_LOGO_URL_KEY, request.getLoginLogoUrl());
        saveConfig(PASSWORD_LOGIN_ENABLED_KEY, request.getPasswordLoginEnabled() == null || Boolean.TRUE.equals(request.getPasswordLoginEnabled()) ? "1" : "0");
        saveConfig(MOBILE_LOGIN_ENABLED_KEY, request.getMobileLoginEnabled() == null || Boolean.TRUE.equals(request.getMobileLoginEnabled()) ? "1" : "0");
        saveConfig(WECHAT_LOGIN_ENABLED_KEY, request.getWechatLoginEnabled() == null || Boolean.TRUE.equals(request.getWechatLoginEnabled()) ? "1" : "0");
        saveConfig(WECHAT_LOGIN_ICON_KEY, request.getWechatLoginIcon());
        saveConfig(ACCOUNT_LOGIN_ICON_KEY, request.getAccountLoginIcon());
        saveConfig(MOBILE_LOGIN_ICON_KEY, request.getMobileLoginIcon());
        saveConfig(TAB_HOME_ICON_KEY, request.getTabHomeIcon());
        saveConfig(TAB_TEMPLATE_ICON_KEY, request.getTabTemplateIcon());
        saveConfig(TAB_HISTORY_ICON_KEY, request.getTabHistoryIcon());
        saveConfig(TAB_PROFILE_ICON_KEY, request.getTabProfileIcon());
        saveConfig(GENERATE_LOADING_ICON_KEY, request.getGenerateLoadingIcon());
        saveConfig(WECHAT_PAY_ICON_KEY, request.getWechatPayIcon());
        saveConfig(ALIPAY_ICON_KEY, request.getAlipayIcon());
        saveConfig(COPY_ICON_KEY, request.getCopyIcon());
        saveConfig(MEMBER_PROMO_ICON_KEY, request.getMemberPromoIcon());
        saveConfig(AGENT_PROMO_ICON_KEY, request.getAgentPromoIcon());
        saveConfig(AGENT_REWARD_ORDER_ICON_KEY, request.getAgentRewardOrderIcon());
        saveConfig(AGENT_INCOME_ICON_KEY, request.getAgentIncomeIcon());
        saveConfig(AGENT_CUSTOMERS_ICON_KEY, request.getAgentCustomersIcon());
        saveConfig(AGENT_INVITE_ICON_KEY, request.getAgentInviteIcon());
        saveConfig(HOME_HERO_IMAGE_KEY, request.getHomeHeroImage());
        saveConfig(HOME_ARTICLE_CARD_ENABLED_KEY, request.getHomeArticleCardEnabled() == null || Boolean.TRUE.equals(request.getHomeArticleCardEnabled()) ? "1" : "0");
        saveConfig(HOME_LINK_CARD_ENABLED_KEY, request.getHomeLinkCardEnabled() == null || Boolean.TRUE.equals(request.getHomeLinkCardEnabled()) ? "1" : "0");
        saveConfig(HOME_COPY_CARD_ENABLED_KEY, request.getHomeCopyCardEnabled() == null || Boolean.TRUE.equals(request.getHomeCopyCardEnabled()) ? "1" : "0");
        saveConfig(HOME_ARTICLE_CARD_IMAGE_KEY, request.getHomeArticleCardImage());
        saveConfig(HOME_LINK_CARD_IMAGE_KEY, request.getHomeLinkCardImage());
        saveConfig(HOME_COPY_CARD_IMAGE_KEY, request.getHomeCopyCardImage());
    }

    public PageResponse<AnnouncementResponse> announcementPage(int page, int pageSize, String keyword, Integer enabled) {
        int safePage = Math.max(page, 1);
        int safePageSize = Math.min(Math.max(pageSize, 1), 100);
        QueryParts query = announcementQuery(keyword, enabled, false);
        query.sql += " ORDER BY sort_order ASC, id DESC LIMIT ? OFFSET ?";
        query.args.add(safePageSize);
        query.args.add((safePage - 1) * safePageSize);
        List<AnnouncementResponse> records = jdbcTemplate.query(query.sql, (rs, rowNum) -> mapAnnouncement(rs), query.args.toArray());
        return new PageResponse<AnnouncementResponse>(safePage, safePageSize, countAnnouncements(keyword, enabled), records);
    }

    public Long createAnnouncement(AnnouncementSaveRequest request) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO app_announcement (title, content, enabled, sort_order) VALUES (?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            bindAnnouncement(statement, request);
            return statement;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    public void updateAnnouncement(Long id, AnnouncementSaveRequest request) {
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "UPDATE app_announcement SET title = ?, content = ?, enabled = ?, sort_order = ?, updated_at = NOW() WHERE id = ?"
            );
            bindAnnouncement(statement, request);
            statement.setLong(5, id);
            return statement;
        });
    }

    public void updateAnnouncementEnabled(Long id, int enabled) {
        jdbcTemplate.update("UPDATE app_announcement SET enabled = ?, updated_at = NOW() WHERE id = ?", enabled, id);
    }

    public void deleteAnnouncement(Long id) {
        jdbcTemplate.update("DELETE FROM app_announcement WHERE id = ?", id);
    }

    public void deleteAnnouncements(List<Long> ids) {
        jdbcTemplate.update(
                "DELETE FROM app_announcement WHERE id IN (" + String.join(",", java.util.Collections.nCopies(ids.size(), "?")) + ")",
                ids.toArray()
        );
    }

    public AnnouncementResponse activeAnnouncement() {
        List<AnnouncementResponse> records = jdbcTemplate.query(
                "SELECT id, title, content, enabled, sort_order, created_at, updated_at FROM app_announcement " +
                        "WHERE enabled = 1 ORDER BY sort_order ASC, id DESC LIMIT 1",
                (rs, rowNum) -> mapAnnouncement(rs)
        );
        return records.isEmpty() ? null : records.get(0);
    }

    public int freeTrialGenerateCount() {
        String value = config(FREE_TRIAL_GENERATE_COUNT_KEY);
        if (!StringUtils.hasText(value)) {
            return 10;
        }
        try {
            return Math.max(Integer.parseInt(value.trim()), 0);
        } catch (NumberFormatException ex) {
            return 10;
        }
    }

    public void saveFreeTrialGenerateCount(int count) {
        saveConfig(FREE_TRIAL_GENERATE_COUNT_KEY, String.valueOf(Math.max(count, 0)));
    }

    public Long createFeedback(Long userId, FeedbackSubmitRequest request) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO user_feedback (user_id, feedback_type, content, contact, status) VALUES (?, ?, ?, ?, 'PENDING')",
                    Statement.RETURN_GENERATED_KEYS
            );
            if (userId == null) {
                statement.setObject(1, null);
            } else {
                statement.setLong(1, userId);
            }
            statement.setString(2, request.getFeedbackType());
            statement.setString(3, request.getContent());
            statement.setString(4, request.getContact());
            return statement;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    public List<TutorialCategoryResponse> tutorialCategories(boolean onlyEnabled) {
        String sql = "SELECT id, name, sort_order, enabled, created_at FROM tutorial_category";
        if (onlyEnabled) {
            sql += " WHERE enabled = 1";
        }
        sql += " ORDER BY sort_order ASC, id ASC";
        return jdbcTemplate.query(sql, (rs, rowNum) -> mapTutorialCategory(rs));
    }

    public TutorialCategoryResponse findTutorialCategory(Long id) {
        List<TutorialCategoryResponse> records = jdbcTemplate.query(
                "SELECT id, name, sort_order, enabled, created_at FROM tutorial_category WHERE id = ? LIMIT 1",
                (rs, rowNum) -> mapTutorialCategory(rs),
                id
        );
        return records.isEmpty() ? null : records.get(0);
    }

    public Long createTutorialCategory(TutorialCategorySaveRequest request) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO tutorial_category (name, sort_order, enabled) VALUES (?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            statement.setString(1, request.getName());
            statement.setInt(2, request.getSortOrder() == null ? 0 : request.getSortOrder());
            statement.setInt(3, request.getEnabled() == null ? 1 : request.getEnabled());
            return statement;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    public void updateTutorialCategory(Long id, TutorialCategorySaveRequest request) {
        jdbcTemplate.update(
                "UPDATE tutorial_category SET name = ?, sort_order = ?, enabled = ?, updated_at = NOW() WHERE id = ?",
                request.getName(),
                request.getSortOrder() == null ? 0 : request.getSortOrder(),
                request.getEnabled() == null ? 1 : request.getEnabled(),
                id
        );
    }

    public void deleteTutorialCategory(Long id) {
        jdbcTemplate.update("UPDATE tutorial_article SET category_id = NULL, updated_at = NOW() WHERE category_id = ?", id);
        jdbcTemplate.update("DELETE FROM tutorial_category WHERE id = ?", id);
    }

    public PageResponse<TutorialArticleResponse> tutorialArticlePage(int page, int pageSize, String keyword, Long categoryId, Integer enabled) {
        int safePage = Math.max(page, 1);
        int safePageSize = Math.min(Math.max(pageSize, 1), 100);
        QueryParts query = tutorialArticleQuery(keyword, categoryId, enabled, false);
        query.sql += " ORDER BY a.sort_order ASC, a.id DESC LIMIT ? OFFSET ?";
        query.args.add(safePageSize);
        query.args.add((safePage - 1) * safePageSize);
        List<TutorialArticleResponse> records = jdbcTemplate.query(query.sql, (rs, rowNum) -> mapTutorialArticle(rs, true), query.args.toArray());
        return new PageResponse<TutorialArticleResponse>(safePage, safePageSize, countTutorialArticles(keyword, categoryId, enabled), records);
    }

    public Long createTutorialArticle(TutorialArticleSaveRequest request) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO tutorial_article (category_id, title, summary, cover_url, content, enabled, sort_order) VALUES (?, ?, ?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            bindTutorialArticle(statement, request);
            return statement;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    public void updateTutorialArticle(Long id, TutorialArticleSaveRequest request) {
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "UPDATE tutorial_article SET category_id = ?, title = ?, summary = ?, cover_url = ?, content = ?, enabled = ?, sort_order = ?, updated_at = NOW() WHERE id = ?"
            );
            bindTutorialArticle(statement, request);
            statement.setLong(8, id);
            return statement;
        });
    }

    public void updateTutorialArticleEnabled(Long id, int enabled) {
        jdbcTemplate.update("UPDATE tutorial_article SET enabled = ?, updated_at = NOW() WHERE id = ?", enabled, id);
    }

    public void deleteTutorialArticle(Long id) {
        jdbcTemplate.update("DELETE FROM tutorial_article WHERE id = ?", id);
    }

    public TutorialArticleResponse tutorialArticleDetail(Long id, boolean onlyEnabled, boolean increaseViewCount) {
        if (increaseViewCount) {
            jdbcTemplate.update("UPDATE tutorial_article SET view_count = view_count + 1 WHERE id = ?" + (onlyEnabled ? " AND enabled = 1" : ""), id);
        }
        String sql = "SELECT a.id, a.category_id, c.name AS category_name, a.title, a.summary, a.cover_url, a.content, " +
                "a.view_count, a.enabled, a.sort_order, a.created_at, a.updated_at FROM tutorial_article a " +
                "LEFT JOIN tutorial_category c ON a.category_id = c.id WHERE a.id = ?";
        if (onlyEnabled) {
            sql += " AND a.enabled = 1";
        }
        sql += " LIMIT 1";
        List<TutorialArticleResponse> records = jdbcTemplate.query(sql, (rs, rowNum) -> mapTutorialArticle(rs, true), id);
        return records.isEmpty() ? null : records.get(0);
    }

    public List<ArticleChannelResponse> articleChannels(boolean onlyEnabled) {
        String sql = "SELECT id, name, hot, sort_order, enabled, created_at FROM article_channel";
        if (onlyEnabled) {
            sql += " WHERE enabled = 1";
        }
        sql += " ORDER BY sort_order ASC, id ASC";
        return jdbcTemplate.query(sql, (rs, rowNum) -> mapArticleChannel(rs));
    }

    public ArticleChannelResponse findArticleChannel(Long id) {
        List<ArticleChannelResponse> records = jdbcTemplate.query(
                "SELECT id, name, hot, sort_order, enabled, created_at FROM article_channel WHERE id = ? LIMIT 1",
                (rs, rowNum) -> mapArticleChannel(rs),
                id
        );
        return records.isEmpty() ? null : records.get(0);
    }

    public Long createArticleChannel(ArticleChannelSaveRequest request) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO article_channel (name, hot, sort_order, enabled) VALUES (?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            bindArticleChannel(statement, request);
            return statement;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    public void updateArticleChannel(Long id, ArticleChannelSaveRequest request) {
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "UPDATE article_channel SET name = ?, hot = ?, sort_order = ?, enabled = ?, updated_at = NOW() WHERE id = ?"
            );
            bindArticleChannel(statement, request);
            statement.setLong(5, id);
            return statement;
        });
    }

    public void updateArticleChannelEnabled(Long id, int enabled) {
        jdbcTemplate.update("UPDATE article_channel SET enabled = ?, updated_at = NOW() WHERE id = ?", enabled, id);
    }

    public void deleteArticleChannel(Long id) {
        jdbcTemplate.update("DELETE FROM article_channel WHERE id = ?", id);
    }

    private long countAnnouncements(String keyword, Integer enabled) {
        QueryParts query = announcementQuery(keyword, enabled, true);
        Long count = jdbcTemplate.queryForObject(query.sql, query.args.toArray(), Long.class);
        return count == null ? 0 : count;
    }

    private long countTutorialArticles(String keyword, Long categoryId, Integer enabled) {
        QueryParts query = tutorialArticleQuery(keyword, categoryId, enabled, true);
        Long count = jdbcTemplate.queryForObject(query.sql, query.args.toArray(), Long.class);
        return count == null ? 0 : count;
    }

    public long countFeedback(String keyword, String status) {
        QueryParts query = feedbackQuery(keyword, status, true);
        Long count = jdbcTemplate.queryForObject(query.sql, query.args.toArray(), Long.class);
        return count == null ? 0 : count;
    }

    public PageResponse<FeedbackResponse> feedbackPage(int page, int pageSize, String keyword, String status) {
        int safePage = Math.max(page, 1);
        int safePageSize = Math.min(Math.max(pageSize, 1), 100);
        QueryParts query = feedbackQuery(keyword, status, false);
        query.sql += " ORDER BY f.created_at DESC, f.id DESC LIMIT ? OFFSET ?";
        query.args.add(safePageSize);
        query.args.add((safePage - 1) * safePageSize);
        List<FeedbackResponse> records = jdbcTemplate.query(query.sql, (rs, rowNum) -> {
            FeedbackResponse item = new FeedbackResponse();
            item.setId(rs.getLong("id"));
            long userId = rs.getLong("user_id");
            item.setUserId(rs.wasNull() ? null : userId);
            item.setUsername(rs.getString("username"));
            item.setFeedbackType(rs.getString("feedback_type"));
            item.setContent(rs.getString("content"));
            item.setContact(rs.getString("contact"));
            item.setStatus(rs.getString("status"));
            item.setCreatedAt(rs.getTimestamp("created_at"));
            return item;
        }, query.args.toArray());
        return new PageResponse<FeedbackResponse>(safePage, safePageSize, countFeedback(keyword, status), records);
    }

    public void updateFeedbackStatus(Long id, String status) {
        jdbcTemplate.update("UPDATE user_feedback SET status = ?, updated_at = NOW() WHERE id = ?", status, id);
    }

    public void deleteFeedback(List<Long> ids) {
        jdbcTemplate.update(
                "DELETE FROM user_feedback WHERE id IN (" + String.join(",", java.util.Collections.nCopies(ids.size(), "?")) + ")",
                ids.toArray()
        );
    }

    private String config(String key) {
        List<String> list = jdbcTemplate.query(
                "SELECT config_value FROM app_config WHERE config_key = ? LIMIT 1",
                (rs, rowNum) -> rs.getString("config_value"),
                key
        );
        return list.isEmpty() ? "" : list.get(0);
    }

    private Map<String, String> configs(List<String> keys) {
        if (keys == null || keys.isEmpty()) {
            return new HashMap<String, String>();
        }
        String placeholders = placeholders(keys.size());
        return jdbcTemplate.query(
                "SELECT config_key, config_value FROM app_config WHERE config_key IN (" + placeholders + ")",
                keys.toArray(),
                rs -> {
                    Map<String, String> result = new HashMap<String, String>();
                    while (rs.next()) {
                        result.put(rs.getString("config_key"), rs.getString("config_value"));
                    }
                    return result;
                }
        );
    }

    private String profileMenuIcon(String code) {
        List<String> list = jdbcTemplate.query(
                "SELECT icon FROM profile_menu WHERE code = ? LIMIT 1",
                (rs, rowNum) -> rs.getString("icon"),
                code
        );
        return list.isEmpty() ? "" : list.get(0);
    }

    private Map<String, String> profileMenuIcons(List<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return new HashMap<String, String>();
        }
        String placeholders = placeholders(codes.size());
        return jdbcTemplate.query(
                "SELECT code, icon FROM profile_menu WHERE code IN (" + placeholders + ")",
                codes.toArray(),
                rs -> {
                    Map<String, String> result = new HashMap<String, String>();
                    while (rs.next()) {
                        result.put(rs.getString("code"), rs.getString("icon"));
                    }
                    return result;
                }
        );
    }

    private String value(Map<String, String> values, String key) {
        String value = values.get(key);
        return value == null ? "" : value;
    }

    private Boolean booleanValue(Map<String, String> values, String key, boolean defaultValue) {
        String value = value(values, key);
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        String normalized = value.trim().toLowerCase(java.util.Locale.ROOT);
        return "1".equals(normalized) || "true".equals(normalized) || "yes".equals(normalized);
    }

    private String placeholders(int count) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) {
                builder.append(",");
            }
            builder.append("?");
        }
        return builder.toString();
    }

    private void saveProfileMenuIcon(String code, String name, String actionValue, String icon, int sortOrder) {
        jdbcTemplate.update(
                "INSERT INTO profile_menu (code, name, icon, action_type, action_value, sort_order, enabled) " +
                        "VALUES (?, ?, ?, 'ROUTE', ?, ?, 1) ON DUPLICATE KEY UPDATE " +
                        "name = VALUES(name), icon = VALUES(icon), action_type = 'ROUTE', " +
                        "action_value = VALUES(action_value), sort_order = VALUES(sort_order), updated_at = NOW()",
                code,
                name,
                icon == null ? "" : icon.trim(),
                actionValue,
                sortOrder
        );
    }

    private String configOrEnv(String key, String envName) {
        String value = config(key);
        return StringUtils.hasText(value) ? value : env(envName);
    }

    private String templateCode(String key, String envName, String defaultValue) {
        return stringOrDefault(configOrEnv(key, envName), defaultValue);
    }

    private String templateCodeForScene(String scene, SmsConfigResponse response) {
        String fallback = stringOrDefault(response.getTemplateCode(), response.getLoginTemplateCode());
        if (!StringUtils.hasText(scene)) {
            return fallback;
        }
        String normalized = scene.trim().toUpperCase(java.util.Locale.ROOT);
        if ("LOGIN".equals(normalized)) {
            return stringOrDefault(response.getLoginTemplateCode(), fallback);
        }
        if ("CHANGE_MOBILE".equals(normalized)) {
            return stringOrDefault(response.getChangeMobileTemplateCode(), fallback);
        }
        if ("RESET_PASSWORD".equals(normalized)) {
            return stringOrDefault(response.getResetPasswordTemplateCode(), fallback);
        }
        if ("BIND_MOBILE".equals(normalized)) {
            return stringOrDefault(response.getBindMobileTemplateCode(), fallback);
        }
        if ("VERIFY_BOUND_MOBILE".equals(normalized)) {
            return stringOrDefault(response.getVerifyMobileTemplateCode(), fallback);
        }
        return fallback;
    }

    private String env(String name) {
        String value = System.getenv(name);
        return value == null ? "" : value.trim();
    }

    private String stringOrDefault(String value, String defaultValue) {
        return StringUtils.hasText(value) ? value : defaultValue;
    }

    private String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private Integer intConfigOrEnv(String key, String envName, int defaultValue) {
        String value = configOrEnv(key, envName);
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    private Integer booleanConfigOrEnv(String key, String envName, boolean defaultValue) {
        String value = configOrEnv(key, envName);
        if (!StringUtils.hasText(value)) {
            return defaultValue ? 1 : 0;
        }
        String normalized = value.trim().toLowerCase(java.util.Locale.ROOT);
        return "1".equals(normalized) || "true".equals(normalized) || "yes".equals(normalized) ? 1 : 0;
    }

    private Boolean booleanConfig(String key, boolean defaultValue) {
        String value = config(key);
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        String normalized = value.trim().toLowerCase(java.util.Locale.ROOT);
        return "1".equals(normalized) || "true".equals(normalized) || "yes".equals(normalized);
    }

    private void saveConfig(String key, String value) {
        jdbcTemplate.update(
                "INSERT INTO app_config (config_key, config_value, updated_at) VALUES (?, ?, NOW()) " +
                        "ON DUPLICATE KEY UPDATE config_value = VALUES(config_value), updated_at = NOW()",
                key,
                value == null ? "" : value.trim()
        );
    }

    private QueryParts announcementQuery(String keyword, Integer enabled, boolean count) {
        QueryParts query = new QueryParts();
        query.sql = count
                ? "SELECT COUNT(*) FROM app_announcement WHERE 1 = 1"
                : "SELECT id, title, content, enabled, sort_order, created_at, updated_at FROM app_announcement WHERE 1 = 1";
        if (StringUtils.hasText(keyword)) {
            query.sql += " AND (title LIKE ? OR content LIKE ?)";
            String like = "%" + keyword.trim() + "%";
            query.args.add(like);
            query.args.add(like);
        }
        if (enabled != null) {
            query.sql += " AND enabled = ?";
            query.args.add(enabled);
        }
        return query;
    }

    private AnnouncementResponse mapAnnouncement(java.sql.ResultSet rs) throws java.sql.SQLException {
        AnnouncementResponse item = new AnnouncementResponse();
        item.setId(rs.getLong("id"));
        item.setTitle(rs.getString("title"));
        item.setContent(rs.getString("content"));
        item.setEnabled(rs.getInt("enabled"));
        item.setSortOrder(rs.getInt("sort_order"));
        item.setCreatedAt(rs.getTimestamp("created_at"));
        item.setUpdatedAt(rs.getTimestamp("updated_at"));
        return item;
    }

    private TutorialCategoryResponse mapTutorialCategory(java.sql.ResultSet rs) throws java.sql.SQLException {
        TutorialCategoryResponse item = new TutorialCategoryResponse();
        item.setId(rs.getLong("id"));
        item.setName(rs.getString("name"));
        item.setSortOrder(rs.getInt("sort_order"));
        item.setEnabled(rs.getInt("enabled"));
        item.setCreatedAt(rs.getTimestamp("created_at"));
        return item;
    }

    private TutorialArticleResponse mapTutorialArticle(java.sql.ResultSet rs, boolean includeContent) throws java.sql.SQLException {
        TutorialArticleResponse item = new TutorialArticleResponse();
        item.setId(rs.getLong("id"));
        long categoryId = rs.getLong("category_id");
        item.setCategoryId(rs.wasNull() ? null : categoryId);
        item.setCategoryName(rs.getString("category_name"));
        item.setTitle(rs.getString("title"));
        item.setSummary(rs.getString("summary"));
        item.setCoverUrl(rs.getString("cover_url"));
        item.setContent(includeContent ? rs.getString("content") : "");
        item.setViewCount(rs.getLong("view_count"));
        item.setEnabled(rs.getInt("enabled"));
        item.setSortOrder(rs.getInt("sort_order"));
        item.setCreatedAt(rs.getTimestamp("created_at"));
        item.setUpdatedAt(rs.getTimestamp("updated_at"));
        return item;
    }

    private ArticleChannelResponse mapArticleChannel(java.sql.ResultSet rs) throws java.sql.SQLException {
        ArticleChannelResponse item = new ArticleChannelResponse();
        item.setId(rs.getLong("id"));
        item.setName(rs.getString("name"));
        item.setHot(rs.getInt("hot"));
        item.setSortOrder(rs.getInt("sort_order"));
        item.setEnabled(rs.getInt("enabled"));
        item.setCreatedAt(rs.getTimestamp("created_at"));
        return item;
    }

    private void bindArticleChannel(PreparedStatement statement, ArticleChannelSaveRequest request) throws java.sql.SQLException {
        statement.setString(1, request.getName());
        statement.setInt(2, request.getHot() != null && request.getHot() == 1 ? 1 : 0);
        statement.setInt(3, request.getSortOrder() == null ? 0 : request.getSortOrder());
        statement.setInt(4, request.getEnabled() != null && request.getEnabled() == 0 ? 0 : 1);
    }

    private void bindTutorialArticle(PreparedStatement statement, TutorialArticleSaveRequest request) throws java.sql.SQLException {
        if (request.getCategoryId() == null) {
            statement.setObject(1, null);
        } else {
            statement.setLong(1, request.getCategoryId());
        }
        statement.setString(2, request.getTitle());
        statement.setString(3, request.getSummary());
        statement.setString(4, request.getCoverUrl());
        statement.setString(5, request.getContent());
        statement.setInt(6, request.getEnabled() == null ? 1 : request.getEnabled());
        statement.setInt(7, request.getSortOrder() == null ? 0 : request.getSortOrder());
    }

    private QueryParts tutorialArticleQuery(String keyword, Long categoryId, Integer enabled, boolean count) {
        QueryParts query = new QueryParts();
        query.sql = count
                ? "SELECT COUNT(*) FROM tutorial_article a LEFT JOIN tutorial_category c ON a.category_id = c.id WHERE 1 = 1"
                : "SELECT a.id, a.category_id, c.name AS category_name, a.title, a.summary, a.cover_url, a.content, " +
                "a.view_count, a.enabled, a.sort_order, a.created_at, a.updated_at FROM tutorial_article a " +
                "LEFT JOIN tutorial_category c ON a.category_id = c.id WHERE 1 = 1";
        if (StringUtils.hasText(keyword)) {
            query.sql += " AND (a.title LIKE ? OR a.summary LIKE ? OR a.content LIKE ?)";
            String like = "%" + keyword.trim() + "%";
            query.args.add(like);
            query.args.add(like);
            query.args.add(like);
        }
        if (categoryId != null && categoryId > 0) {
            query.sql += " AND a.category_id = ?";
            query.args.add(categoryId);
        }
        if (enabled != null) {
            query.sql += " AND a.enabled = ?";
            query.args.add(enabled);
        }
        return query;
    }

    private void bindAnnouncement(PreparedStatement statement, AnnouncementSaveRequest request) throws java.sql.SQLException {
        statement.setString(1, request.getTitle());
        statement.setString(2, request.getContent());
        statement.setInt(3, request.getEnabled() == null ? 0 : request.getEnabled());
        statement.setInt(4, request.getSortOrder() == null ? 0 : request.getSortOrder());
    }

    private QueryParts feedbackQuery(String keyword, String status, boolean count) {
        QueryParts query = new QueryParts();
        query.sql = count
                ? "SELECT COUNT(*) FROM user_feedback f LEFT JOIN sys_user u ON f.user_id = u.id WHERE 1 = 1"
                : "SELECT f.id, f.user_id, u.username, f.feedback_type, f.content, f.contact, f.status, f.created_at " +
                "FROM user_feedback f LEFT JOIN sys_user u ON f.user_id = u.id WHERE 1 = 1";
        if (StringUtils.hasText(keyword)) {
            query.sql += " AND (f.content LIKE ? OR f.contact LIKE ? OR u.username LIKE ?)";
            String like = "%" + keyword.trim() + "%";
            query.args.add(like);
            query.args.add(like);
            query.args.add(like);
        }
        if (StringUtils.hasText(status)) {
            query.sql += " AND f.status = ?";
            query.args.add(status.trim());
        }
        return query;
    }

    private static class QueryParts {
        private String sql;
        private final List<Object> args = new ArrayList<Object>();
    }
}
