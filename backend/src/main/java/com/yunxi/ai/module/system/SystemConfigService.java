package com.yunxi.ai.module.system;

import com.yunxi.ai.common.api.ErrorCode;
import com.yunxi.ai.common.exception.BusinessException;
import com.yunxi.ai.common.security.AuthTokenResolver;
import com.yunxi.ai.module.auth.store.AuthTokenStore;
import com.yunxi.ai.module.generation.dto.PageResponse;
import com.yunxi.ai.module.system.dto.AnnouncementResponse;
import com.yunxi.ai.module.system.dto.AnnouncementSaveRequest;
import com.yunxi.ai.module.system.dto.ArticleChannelResponse;
import com.yunxi.ai.module.system.dto.ArticleChannelSaveRequest;
import com.yunxi.ai.module.system.dto.ContentPageResponse;
import com.yunxi.ai.module.system.dto.ContentPageSaveRequest;
import com.yunxi.ai.module.system.dto.CustomerServiceConfigResponse;
import com.yunxi.ai.module.system.dto.CustomerServiceConfigSaveRequest;
import com.yunxi.ai.module.system.dto.FeedbackResponse;
import com.yunxi.ai.module.system.dto.FeedbackSubmitRequest;
import com.yunxi.ai.module.system.dto.MailConfigResponse;
import com.yunxi.ai.module.system.dto.MailConfigSaveRequest;
import com.yunxi.ai.module.system.dto.MailSendRequest;
import com.yunxi.ai.module.system.dto.MailSendResponse;
import com.yunxi.ai.module.system.dto.MailTemplateResponse;
import com.yunxi.ai.module.system.dto.MailTemplateSaveRequest;
import com.yunxi.ai.module.system.dto.SmsConfigResponse;
import com.yunxi.ai.module.system.dto.SmsConfigSaveRequest;
import com.yunxi.ai.module.system.dto.TutorialArticleResponse;
import com.yunxi.ai.module.system.dto.TutorialArticleSaveRequest;
import com.yunxi.ai.module.system.dto.TutorialCategoryResponse;
import com.yunxi.ai.module.system.dto.TutorialCategorySaveRequest;
import com.yunxi.ai.module.system.dto.UiIconConfigResponse;
import com.yunxi.ai.module.system.dto.UiIconConfigSaveRequest;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

@Service
public class SystemConfigService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final long UI_ICON_CACHE_TTL_MS = 60_000L;

    private final SystemConfigRepository repository;
    private final AuthTokenStore authTokenStore;
    private final MailDeliveryService mailDeliveryService;
    private final Object uiIconCacheLock = new Object();
    private volatile UiIconConfigResponse uiIconCache;
    private volatile long uiIconCacheExpireAt;

    public SystemConfigService(SystemConfigRepository repository,
                               AuthTokenStore authTokenStore,
                               MailDeliveryService mailDeliveryService) {
        this.repository = repository;
        this.authTokenStore = authTokenStore;
        this.mailDeliveryService = mailDeliveryService;
    }

    public ContentPageResponse content(String code) {
        String normalized = normalizeContentCode(code);
        ContentPageResponse content = repository.findContent(normalized);
        if (content == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "内容不存在");
        }
        return content;
    }

    public ContentPageResponse saveContent(String code, ContentPageSaveRequest request) {
        String normalized = normalizeContentCode(code);
        String title = trimRequired(request.getTitle(), "标题不能为空");
        String content = "GENERATE_RESULT_HINT".equals(normalized)
                ? (request.getContent() == null ? "" : request.getContent().trim())
                : trimRequired(request.getContent(), "内容不能为空");
        repository.saveContent(normalized, title, content);
        return new ContentPageResponse(normalized, title, content);
    }

    public CustomerServiceConfigResponse customerServiceConfig() {
        return repository.customerServiceConfig();
    }

    public CustomerServiceConfigResponse saveCustomerServiceConfig(CustomerServiceConfigSaveRequest request) {
        String qrUrl = request.getQrUrl() == null ? "" : request.getQrUrl().trim();
        String serviceTime = StringUtils.hasText(request.getServiceTime())
                ? request.getServiceTime().trim()
                : "09:00 - 12:00 至 13:30 - 18:00";
        String tip = StringUtils.hasText(request.getTip())
                ? request.getTip().trim()
                : "请勿着急，客服会在第一时间处理。";
        repository.saveCustomerServiceConfig(qrUrl, serviceTime, tip);
        CustomerServiceConfigResponse response = new CustomerServiceConfigResponse();
        response.setQrUrl(qrUrl);
        response.setServiceTime(serviceTime);
        response.setTip(tip);
        return response;
    }

    public MailConfigResponse mailConfig() {
        return repository.mailConfig();
    }

    public MailConfigResponse saveMailConfig(MailConfigSaveRequest request) {
        request.setHost(trimRequired(request.getHost(), "SMTP服务器不能为空"));
        request.setPort(normalizePort(request.getPort()));
        request.setUsername(trimRequired(request.getUsername(), "邮箱账号不能为空"));
        if (request.getPassword() != null) {
            request.setPassword(request.getPassword().trim());
        }
        request.setFromAddress(trimRequired(request.getFromAddress(), "发件邮箱不能为空"));
        request.setSenderName(StringUtils.hasText(request.getSenderName()) ? request.getSenderName().trim() : "云羲AI");
        request.setSmtpAuth(request.getSmtpAuth() != null && request.getSmtpAuth() == 1 ? 1 : 0);
        request.setStarttlsEnable(request.getStarttlsEnable() != null && request.getStarttlsEnable() == 1 ? 1 : 0);
        request.setSslEnable(request.getSslEnable() != null && request.getSslEnable() == 1 ? 1 : 0);
        request.setCodeExpireMinutes(normalizeExpireMinutes(request.getCodeExpireMinutes()));
        repository.saveMailConfig(request);
        return repository.mailConfig();
    }

    public SmsConfigResponse smsConfig() {
        return repository.smsConfig();
    }

    public SmsConfigResponse saveSmsConfig(SmsConfigSaveRequest request) {
        request.setEnabled(request.getEnabled() != null && request.getEnabled() == 1 ? 1 : 0);
        request.setProvider(trimOptional(request.getProvider()));
        request.setEndpoint(trimOptional(request.getEndpoint()));
        request.setAccessKeyId(trimOptional(request.getAccessKeyId()));
        if (request.getAccessKeySecret() != null) {
            request.setAccessKeySecret(request.getAccessKeySecret().trim());
        }
        request.setSignName(StringUtils.hasText(request.getSignName()) ? request.getSignName().trim() : "云羲AI");
        request.setTemplateCode(trimOptional(request.getTemplateCode()));
        request.setCodeExpireMinutes(normalizeExpireMinutes(request.getCodeExpireMinutes()));
        repository.saveSmsConfig(request);
        return repository.smsConfig();
    }

    public MailTemplateResponse mailTemplate() {
        MailTemplateResponse template = repository.activeMailTemplate("CUSTOM");
        if (template != null) {
            return template;
        }
        MailTemplateResponse response = new MailTemplateResponse();
        response.setName("默认通知模板");
        response.setTemplateType("CUSTOM");
        response.setSubject(repository.customMailSubject());
        response.setContent(repository.customMailContent());
        response.setEnabled(1);
        return response;
    }

    public MailTemplateResponse saveMailTemplate(MailTemplateSaveRequest request) {
        String name = StringUtils.hasText(request.getName()) ? request.getName().trim() : "默认通知模板";
        String templateType = normalizeMailTemplateType(request.getTemplateType(), "CUSTOM");
        String subject = trimRequired(request.getSubject(), "邮件标题不能为空");
        String content = trimRequired(request.getContent(), "邮件内容不能为空");
        MailTemplateResponse active = repository.activeMailTemplate(templateType);
        if (active == null) {
            Long id = repository.createMailTemplate(name, templateType, subject, content);
            repository.activateMailTemplate(id, templateType);
            active = repository.findMailTemplate(id);
        } else {
            repository.updateMailTemplate(active.getId(), name, subject, content);
            active = repository.findMailTemplate(active.getId());
        }
        if ("CUSTOM".equals(templateType)) {
            repository.saveCustomMailTemplate(subject, content);
        }
        return active;
    }

    public List<MailTemplateResponse> mailTemplates(String templateType) {
        return repository.mailTemplates(normalizeMailTemplateType(templateType, "CUSTOM"));
    }

    public MailTemplateResponse createMailTemplate(MailTemplateSaveRequest request) {
        String templateType = normalizeMailTemplateType(request.getTemplateType(), "CUSTOM");
        String name = trimRequired(request.getName(), "模板名称不能为空");
        String subject = trimRequired(request.getSubject(), "邮件标题不能为空");
        String content = trimRequired(request.getContent(), "邮件内容不能为空");
        Long id = repository.createMailTemplate(name, templateType, subject, content);
        return repository.findMailTemplate(id);
    }

    public MailTemplateResponse updateMailTemplate(Long id, MailTemplateSaveRequest request) {
        MailTemplateResponse old = requireMailTemplate(id);
        String name = trimRequired(request.getName(), "模板名称不能为空");
        String subject = trimRequired(request.getSubject(), "邮件标题不能为空");
        String content = trimRequired(request.getContent(), "邮件内容不能为空");
        repository.updateMailTemplate(id, name, subject, content);
        MailTemplateResponse updated = repository.findMailTemplate(id);
        if (updated.getEnabled() != null && updated.getEnabled() == 1 && "CUSTOM".equals(old.getTemplateType())) {
            repository.saveCustomMailTemplate(subject, content);
        }
        return updated;
    }

    public void activateMailTemplate(Long id) {
        MailTemplateResponse template = requireMailTemplate(id);
        repository.activateMailTemplate(id, template.getTemplateType());
        if ("CUSTOM".equals(template.getTemplateType())) {
            repository.saveCustomMailTemplate(template.getSubject(), template.getContent());
        }
    }

    public void deleteMailTemplate(Long id) {
        MailTemplateResponse template = requireMailTemplate(id);
        if (template.getEnabled() != null && template.getEnabled() == 1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "正在使用的模板不能删除，请先启用其他模板");
        }
        repository.deleteMailTemplate(id);
    }

    private MailTemplateResponse requireMailTemplate(Long id) {
        MailTemplateResponse template = repository.findMailTemplate(id);
        if (template == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "邮件模板不存在");
        }
        return template;
    }

    private String normalizeMailTemplateType(String type, String defaultType) {
        String normalized = StringUtils.hasText(type) ? type.trim().toUpperCase(Locale.ROOT) : defaultType;
        if (!"CUSTOM".equals(normalized) && !"VERIFY".equals(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "模板类型错误");
        }
        return normalized;
    }

    public MailTemplateResponse verificationMailTemplate() {
        MailTemplateResponse template = repository.activeMailTemplate("VERIFY");
        if (template == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "验证码邮件模板不存在");
        }
        return template;
    }

    public String renderTemplate(String value, Map<String, String> variables) {
        String result = value == null ? "" : value;
        for (Map.Entry<String, String> entry : variables.entrySet()) {
            result = result.replace("{{" + entry.getKey() + "}}", entry.getValue() == null ? "" : entry.getValue());
        }
        return result;
    }

    public MailSendResponse sendCustomMail(MailSendRequest request) {
        String subject = trimRequired(request.getSubject(), "邮件标题不能为空");
        String content = trimRequired(request.getContent(), "邮件内容不能为空");
        List<MailRecipient> recipients = resolveMailRecipients(request);
        if (recipients.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "没有可发送的邮箱");
        }

        int success = 0;
        int failed = 0;
        MailConfigResponse mailConfig = repository.mailConfig();
        for (MailRecipient recipient : recipients) {
            try {
                String actualSubject = replaceMailVariables(subject, recipient, mailConfig);
                String html = wrapCustomMailHtml(replaceMailVariables(content, recipient, mailConfig), mailConfig);
                String text = stripHtml(html);
                mailDeliveryService.sendHtmlMail(recipient.getEmail(), actualSubject, text, html);
                success++;
            } catch (BusinessException ex) {
                failed++;
            }
        }
        return new MailSendResponse(recipients.size(), success, failed);
    }

    public UiIconConfigResponse uiIconConfig() {
        long now = System.currentTimeMillis();
        UiIconConfigResponse cached = uiIconCache;
        if (cached != null && now < uiIconCacheExpireAt) {
            return cached;
        }
        synchronized (uiIconCacheLock) {
            now = System.currentTimeMillis();
            cached = uiIconCache;
            if (cached != null && now < uiIconCacheExpireAt) {
                return cached;
            }
            UiIconConfigResponse fresh = repository.uiIconConfig();
            uiIconCache = fresh;
            uiIconCacheExpireAt = now + UI_ICON_CACHE_TTL_MS;
            return fresh;
        }
    }

    public UiIconConfigResponse saveUiIconConfig(UiIconConfigSaveRequest request) {
        request.setCustomerServiceIcon(trimOptional(request.getCustomerServiceIcon()));
        request.setSettingsIcon(trimOptional(request.getSettingsIcon()));
        request.setFeedbackIcon(trimOptional(request.getFeedbackIcon()));
        request.setLoginLogoUrl(trimOptional(request.getLoginLogoUrl()));
        request.setWechatLoginIcon(trimOptional(request.getWechatLoginIcon()));
        request.setTabHomeIcon(trimOptional(request.getTabHomeIcon()));
        request.setTabTemplateIcon(trimOptional(request.getTabTemplateIcon()));
        request.setTabHistoryIcon(trimOptional(request.getTabHistoryIcon()));
        request.setTabProfileIcon(trimOptional(request.getTabProfileIcon()));
        request.setGenerateLoadingIcon(trimOptional(request.getGenerateLoadingIcon()));
        request.setWechatPayIcon(trimOptional(request.getWechatPayIcon()));
        request.setAlipayIcon(trimOptional(request.getAlipayIcon()));
        request.setCopyIcon(trimOptional(request.getCopyIcon()));
        request.setMemberPromoIcon(trimOptional(request.getMemberPromoIcon()));
        request.setAgentPromoIcon(trimOptional(request.getAgentPromoIcon()));
        request.setAgentRewardOrderIcon(trimOptional(request.getAgentRewardOrderIcon()));
        request.setAgentIncomeIcon(trimOptional(request.getAgentIncomeIcon()));
        request.setAgentCustomersIcon(trimOptional(request.getAgentCustomersIcon()));
        request.setAgentInviteIcon(trimOptional(request.getAgentInviteIcon()));
        request.setHomeHeroImage(trimOptional(request.getHomeHeroImage()));
        request.setHomeArticleCardEnabled(request.getHomeArticleCardEnabled() == null || Boolean.TRUE.equals(request.getHomeArticleCardEnabled()));
        request.setHomeLinkCardEnabled(request.getHomeLinkCardEnabled() == null || Boolean.TRUE.equals(request.getHomeLinkCardEnabled()));
        request.setHomeCopyCardEnabled(request.getHomeCopyCardEnabled() == null || Boolean.TRUE.equals(request.getHomeCopyCardEnabled()));
        request.setHomeArticleCardImage(trimOptional(request.getHomeArticleCardImage()));
        request.setHomeLinkCardImage(trimOptional(request.getHomeLinkCardImage()));
        request.setHomeCopyCardImage(trimOptional(request.getHomeCopyCardImage()));
        repository.saveUiIconConfig(request);
        clearUiIconCache();
        return uiIconConfig();
    }

    private void clearUiIconCache() {
        synchronized (uiIconCacheLock) {
            uiIconCache = null;
            uiIconCacheExpireAt = 0L;
        }
    }

    public PageResponse<AnnouncementResponse> announcementPage(int page, int pageSize, String keyword, Integer enabled) {
        return repository.announcementPage(page, pageSize, keyword, enabled);
    }

    public Long createAnnouncement(AnnouncementSaveRequest request) {
        normalizeAnnouncement(request);
        return repository.createAnnouncement(request);
    }

    public void updateAnnouncement(Long id, AnnouncementSaveRequest request) {
        normalizeAnnouncement(request);
        repository.updateAnnouncement(id, request);
    }

    public void updateAnnouncementEnabled(Long id, Integer enabled) {
        repository.updateAnnouncementEnabled(id, enabled != null && enabled == 1 ? 1 : 0);
    }

    public void deleteAnnouncement(Long id) {
        repository.deleteAnnouncement(id);
    }

    public void deleteAnnouncements(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请选择要删除的数据");
        }
        repository.deleteAnnouncements(ids);
    }

    public AnnouncementResponse activeAnnouncement() {
        return repository.activeAnnouncement();
    }

    public List<TutorialCategoryResponse> tutorialCategories(boolean onlyEnabled) {
        return repository.tutorialCategories(onlyEnabled);
    }

    public Long createTutorialCategory(TutorialCategorySaveRequest request) {
        normalizeTutorialCategory(request);
        return repository.createTutorialCategory(request);
    }

    public void updateTutorialCategory(Long id, TutorialCategorySaveRequest request) {
        normalizeTutorialCategory(request);
        requireTutorialCategory(id);
        repository.updateTutorialCategory(id, request);
    }

    public void deleteTutorialCategory(Long id) {
        requireTutorialCategory(id);
        repository.deleteTutorialCategory(id);
    }

    public PageResponse<TutorialArticleResponse> tutorialArticlePage(int page, int pageSize, String keyword, Long categoryId, Integer enabled) {
        return repository.tutorialArticlePage(page, pageSize, keyword, categoryId, enabled);
    }

    public Long createTutorialArticle(TutorialArticleSaveRequest request) {
        normalizeTutorialArticle(request);
        return repository.createTutorialArticle(request);
    }

    public void updateTutorialArticle(Long id, TutorialArticleSaveRequest request) {
        normalizeTutorialArticle(request);
        requireTutorialArticle(id, false);
        repository.updateTutorialArticle(id, request);
    }

    public void updateTutorialArticleEnabled(Long id, Integer enabled) {
        requireTutorialArticle(id, false);
        repository.updateTutorialArticleEnabled(id, enabled != null && enabled == 1 ? 1 : 0);
    }

    public void deleteTutorialArticle(Long id) {
        requireTutorialArticle(id, false);
        repository.deleteTutorialArticle(id);
    }

    public TutorialArticleResponse tutorialArticleDetail(Long id) {
        return requireTutorialArticle(id, true);
    }

    public List<ArticleChannelResponse> articleChannels(boolean onlyEnabled) {
        return repository.articleChannels(onlyEnabled);
    }

    public Long createArticleChannel(ArticleChannelSaveRequest request) {
        normalizeArticleChannel(request);
        return repository.createArticleChannel(request);
    }

    public void updateArticleChannel(Long id, ArticleChannelSaveRequest request) {
        normalizeArticleChannel(request);
        requireArticleChannel(id);
        repository.updateArticleChannel(id, request);
    }

    public void updateArticleChannelEnabled(Long id, Integer enabled) {
        requireArticleChannel(id);
        repository.updateArticleChannelEnabled(id, enabled != null && enabled == 1 ? 1 : 0);
    }

    public void deleteArticleChannel(Long id) {
        requireArticleChannel(id);
        repository.deleteArticleChannel(id);
    }

    public Long submitFeedback(String authorization, FeedbackSubmitRequest request) {
        request.setFeedbackType(normalizeFeedbackType(request.getFeedbackType()));
        request.setContent(trimRequired(request.getContent(), "反馈内容不能为空"));
        if (request.getContent().length() > 1000) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "反馈内容不能超过1000字");
        }
        if (request.getContact() != null) {
            request.setContact(request.getContact().trim());
        }
        Long userId = null;
        String token = AuthTokenResolver.resolve(authorization);
        if (StringUtils.hasText(token)) {
            userId = authTokenStore.getUserId(token);
        }
        return repository.createFeedback(userId, request);
    }

    public PageResponse<FeedbackResponse> feedbackPage(int page, int pageSize, String keyword, String status) {
        return repository.feedbackPage(page, pageSize, keyword, status);
    }

    public void updateFeedbackStatus(Long id, String status) {
        repository.updateFeedbackStatus(id, normalizeFeedbackStatus(status));
    }

    public void deleteFeedback(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请选择要删除的数据");
        }
        repository.deleteFeedback(ids);
    }

    private List<MailRecipient> resolveMailRecipients(MailSendRequest request) {
        String targetType = request.getTargetType() == null ? "ALL" : request.getTargetType().trim().toUpperCase(Locale.ROOT);
        if ("SINGLE".equals(targetType)) {
            return parseSingleMailRecipients(request.getSingleEmails());
        }
        if (!"ALL".equals(targetType) && !"MEMBER".equals(targetType) && !"NON_MEMBER".equals(targetType)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请选择正确的发送人群");
        }
        return repository.mailRecipients(targetType);
    }

    private List<MailRecipient> parseSingleMailRecipients(String value) {
        if (!StringUtils.hasText(value)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请输入单独邮箱");
        }
        String[] parts = value.split("[,，;；\\s]+");
        Map<String, MailRecipient> recipients = new LinkedHashMap<String, MailRecipient>();
        for (String part : parts) {
            String email = part == null ? "" : part.trim().toLowerCase(Locale.ROOT);
            if (!StringUtils.hasText(email)) {
                continue;
            }
            if (!EMAIL_PATTERN.matcher(email).matches()) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "邮箱格式错误：" + email);
            }
            recipients.put(email, new MailRecipient(email, email));
        }
        return new ArrayList<MailRecipient>(recipients.values());
    }

    private String replaceMailVariables(String value, MailRecipient recipient, MailConfigResponse mailConfig) {
        String result = value == null ? "" : value;
        String username = StringUtils.hasText(recipient.getUsername()) ? recipient.getUsername() : recipient.getEmail();
        String senderName = StringUtils.hasText(mailConfig.getSenderName()) ? mailConfig.getSenderName() : "云羲AI";
        return result
                .replace("{{邮箱}}", recipient.getEmail())
                .replace("{{email}}", recipient.getEmail())
                .replace("{{用户名}}", username)
                .replace("{{username}}", username)
                .replace("{{发件名称}}", senderName)
                .replace("{{senderName}}", senderName);
    }

    private String wrapCustomMailHtml(String content, MailConfigResponse mailConfig) {
        String senderName = StringUtils.hasText(mailConfig.getSenderName()) ? mailConfig.getSenderName() : "云羲AI";
        return "<!doctype html><html lang=\"zh-CN\"><head><meta charset=\"UTF-8\">" +
                "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\"></head>" +
                "<body style=\"margin:0;padding:0;background:#f5f7fb;color:#111827;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI','PingFang SC','Microsoft YaHei',Arial,sans-serif;\">" +
                "<div style=\"max-width:680px;margin:0 auto;padding:36px 20px;box-sizing:border-box;\">" +
                "<div style=\"background:#ffffff;border-radius:12px;padding:34px 36px;box-shadow:0 8px 28px rgba(15,23,42,.08);\">" +
                "<div style=\"font-size:30px;line-height:1.2;font-weight:800;color:#111827;margin-bottom:28px;\">" + escapeHtml(senderName) + "</div>" +
                "<div style=\"font-size:16px;line-height:1.85;color:#1f2937;\">" + content + "</div>" +
                "<div style=\"height:1px;background:#e5e7eb;margin:34px 0 22px;\"></div>" +
                "<div style=\"font-size:13px;line-height:1.6;color:#8a8f94;\">这是一封系统邮件，请勿直接回复。</div>" +
                "</div></div></body></html>";
    }

    private String stripHtml(String html) {
        return html == null ? "" : html.replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim();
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

    private String normalizeContentCode(String code) {
        String normalized = code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
        if (!"TERMS".equals(normalized)
                && !"PRIVACY".equals(normalized)
                && !"TUTORIAL".equals(normalized)
                && !"AGENT_NOTICE".equals(normalized)
                && !"PAYMENT_AGREEMENT".equals(normalized)
                && !"WITHDRAWAL_RULES".equals(normalized)
                && !"REWARD_RULES".equals(normalized)
                && !"GENERATE_RESULT_HINT".equals(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "内容编码错误");
        }
        return normalized;
    }

    private String normalizeFeedbackType(String type) {
        String normalized = type == null ? "" : type.trim().toUpperCase(Locale.ROOT);
        if (!"FAULT".equals(normalized) && !"SUGGESTION".equals(normalized)
                && !"COMPLAINT".equals(normalized) && !"CONSULT".equals(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "反馈类型错误");
        }
        return normalized;
    }

    private String normalizeFeedbackStatus(String status) {
        String normalized = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);
        if (!"PENDING".equals(normalized) && !"HANDLED".equals(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "反馈状态错误");
        }
        return normalized;
    }

    private void normalizeAnnouncement(AnnouncementSaveRequest request) {
        request.setTitle(trimRequired(request.getTitle(), "公告标题不能为空"));
        request.setContent(trimRequired(request.getContent(), "公告内容不能为空"));
        request.setEnabled(request.getEnabled() != null && request.getEnabled() == 1 ? 1 : 0);
        if (request.getSortOrder() == null) {
            request.setSortOrder(0);
        }
    }

    private void normalizeTutorialCategory(TutorialCategorySaveRequest request) {
        request.setName(trimRequired(request.getName(), "分类名称不能为空"));
        if (request.getSortOrder() == null) {
            request.setSortOrder(0);
        }
        request.setEnabled(request.getEnabled() != null && request.getEnabled() == 0 ? 0 : 1);
    }

    private void normalizeTutorialArticle(TutorialArticleSaveRequest request) {
        request.setTitle(trimRequired(request.getTitle(), "文章标题不能为空"));
        request.setContent(trimRequired(request.getContent(), "文章内容不能为空"));
        request.setSummary(StringUtils.hasText(request.getSummary()) ? request.getSummary().trim() : "");
        request.setCoverUrl(StringUtils.hasText(request.getCoverUrl()) ? request.getCoverUrl().trim() : "");
        if (request.getCategoryId() != null && request.getCategoryId() > 0) {
            requireTutorialCategory(request.getCategoryId());
        } else {
            request.setCategoryId(null);
        }
        if (request.getSortOrder() == null) {
            request.setSortOrder(0);
        }
        request.setEnabled(request.getEnabled() != null && request.getEnabled() == 0 ? 0 : 1);
    }

    private void normalizeArticleChannel(ArticleChannelSaveRequest request) {
        request.setName(trimRequired(request.getName(), "频道名称不能为空"));
        request.setHot(request.getHot() != null && request.getHot() == 1 ? 1 : 0);
        if (request.getSortOrder() == null) {
            request.setSortOrder(0);
        }
        request.setEnabled(request.getEnabled() != null && request.getEnabled() == 0 ? 0 : 1);
    }

    private TutorialCategoryResponse requireTutorialCategory(Long id) {
        TutorialCategoryResponse category = repository.findTutorialCategory(id);
        if (category == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "教程分类不存在");
        }
        return category;
    }

    private TutorialArticleResponse requireTutorialArticle(Long id, boolean onlyEnabled) {
        TutorialArticleResponse article = repository.tutorialArticleDetail(id, onlyEnabled, onlyEnabled);
        if (article == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "教程文章不存在");
        }
        return article;
    }

    private ArticleChannelResponse requireArticleChannel(Long id) {
        ArticleChannelResponse channel = repository.findArticleChannel(id);
        if (channel == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "文章频道不存在");
        }
        return channel;
    }

    private String trimRequired(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, message);
        }
        return value.trim();
    }

    private String trimOptional(String value) {
        return value == null ? "" : value.trim();
    }

    private Integer normalizePort(Integer port) {
        if (port == null || port < 1 || port > 65535) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "端口需在1到65535之间");
        }
        return port;
    }

    private Integer normalizeExpireMinutes(Integer minutes) {
        if (minutes == null) {
            return 10;
        }
        if (minutes < 1 || minutes > 60) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "验证码有效期需在1到60分钟之间");
        }
        return minutes;
    }
}
