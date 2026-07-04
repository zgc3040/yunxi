package com.yunxi.ai.module.system;

import com.yunxi.ai.common.api.ApiResult;
import com.yunxi.ai.module.admin.dto.BatchIdsRequest;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminSystemConfigController {

    private final SystemConfigService service;

    public AdminSystemConfigController(SystemConfigService service) {
        this.service = service;
    }

    @GetMapping("/content/{code}")
    public ApiResult<ContentPageResponse> content(@PathVariable String code) {
        return ApiResult.ok(service.content(code));
    }

    @PutMapping("/content/{code}")
    public ApiResult<ContentPageResponse> saveContent(@PathVariable String code,
                                                      @Valid @RequestBody ContentPageSaveRequest request) {
        return ApiResult.ok(service.saveContent(code, request));
    }

    @GetMapping("/support/customer-service")
    public ApiResult<CustomerServiceConfigResponse> customerServiceConfig() {
        return ApiResult.ok(service.customerServiceConfig());
    }

    @PutMapping("/support/customer-service")
    public ApiResult<CustomerServiceConfigResponse> saveCustomerServiceConfig(@RequestBody CustomerServiceConfigSaveRequest request) {
        return ApiResult.ok(service.saveCustomerServiceConfig(request));
    }

    @GetMapping("/settings/mail")
    public ApiResult<MailConfigResponse> mailConfig() {
        return ApiResult.ok(service.mailConfig());
    }

    @PutMapping("/settings/mail")
    public ApiResult<MailConfigResponse> saveMailConfig(@RequestBody MailConfigSaveRequest request) {
        return ApiResult.ok(service.saveMailConfig(request));
    }

    @GetMapping("/settings/sms")
    public ApiResult<SmsConfigResponse> smsConfig() {
        return ApiResult.ok(service.smsConfig());
    }

    @PutMapping("/settings/sms")
    public ApiResult<SmsConfigResponse> saveSmsConfig(@RequestBody SmsConfigSaveRequest request) {
        return ApiResult.ok(service.saveSmsConfig(request));
    }

    @GetMapping("/settings/mail-template")
    public ApiResult<MailTemplateResponse> mailTemplate() {
        return ApiResult.ok(service.mailTemplate());
    }

    @PutMapping("/settings/mail-template")
    public ApiResult<MailTemplateResponse> saveMailTemplate(@RequestBody MailTemplateSaveRequest request) {
        return ApiResult.ok(service.saveMailTemplate(request));
    }

    @GetMapping("/settings/mail-templates")
    public ApiResult<java.util.List<MailTemplateResponse>> mailTemplates(@RequestParam(required = false) String templateType) {
        return ApiResult.ok(service.mailTemplates(templateType));
    }

    @PostMapping("/settings/mail-templates")
    public ApiResult<MailTemplateResponse> createMailTemplate(@RequestBody MailTemplateSaveRequest request) {
        return ApiResult.ok(service.createMailTemplate(request));
    }

    @PutMapping("/settings/mail-templates/{id}")
    public ApiResult<MailTemplateResponse> updateMailTemplate(@PathVariable Long id, @RequestBody MailTemplateSaveRequest request) {
        return ApiResult.ok(service.updateMailTemplate(id, request));
    }

    @PatchMapping("/settings/mail-templates/{id}/active")
    public ApiResult<Void> activateMailTemplate(@PathVariable Long id) {
        service.activateMailTemplate(id);
        return ApiResult.ok(null);
    }

    @DeleteMapping("/settings/mail-templates/{id}")
    public ApiResult<Void> deleteMailTemplate(@PathVariable Long id) {
        service.deleteMailTemplate(id);
        return ApiResult.ok(null);
    }

    @PostMapping("/settings/mail-send")
    public ApiResult<MailSendResponse> sendMail(@RequestBody MailSendRequest request) {
        return ApiResult.ok(service.sendCustomMail(request));
    }

    @GetMapping("/settings/ui-icons")
    public ApiResult<UiIconConfigResponse> uiIconConfig() {
        return ApiResult.ok(service.uiIconConfig());
    }

    @PutMapping("/settings/ui-icons")
    public ApiResult<UiIconConfigResponse> saveUiIconConfig(@RequestBody UiIconConfigSaveRequest request) {
        return ApiResult.ok(service.saveUiIconConfig(request));
    }

    @GetMapping("/announcements")
    public ApiResult<PageResponse<AnnouncementResponse>> announcements(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer enabled) {
        return ApiResult.ok(service.announcementPage(page, pageSize, keyword, enabled));
    }

    @PostMapping("/announcements")
    public ApiResult<Long> createAnnouncement(@Valid @RequestBody AnnouncementSaveRequest request) {
        return ApiResult.ok(service.createAnnouncement(request));
    }

    @PutMapping("/announcements/{id}")
    public ApiResult<Void> updateAnnouncement(@PathVariable Long id,
                                              @Valid @RequestBody AnnouncementSaveRequest request) {
        service.updateAnnouncement(id, request);
        return ApiResult.ok(null);
    }

    @PatchMapping("/announcements/{id}/enabled")
    public ApiResult<Void> updateAnnouncementEnabled(@PathVariable Long id, @RequestBody Map<String, Integer> request) {
        service.updateAnnouncementEnabled(id, request.get("enabled"));
        return ApiResult.ok(null);
    }

    @DeleteMapping("/announcements/{id}")
    public ApiResult<Void> deleteAnnouncement(@PathVariable Long id) {
        service.deleteAnnouncement(id);
        return ApiResult.ok(null);
    }

    @PostMapping("/announcements/batch-delete")
    public ApiResult<Void> deleteAnnouncements(@Valid @RequestBody BatchIdsRequest request) {
        service.deleteAnnouncements(request.getIds());
        return ApiResult.ok(null);
    }

    @GetMapping("/tutorial/categories")
    public ApiResult<java.util.List<TutorialCategoryResponse>> tutorialCategories() {
        return ApiResult.ok(service.tutorialCategories(false));
    }

    @PostMapping("/tutorial/categories")
    public ApiResult<Long> createTutorialCategory(@RequestBody TutorialCategorySaveRequest request) {
        return ApiResult.ok(service.createTutorialCategory(request));
    }

    @PutMapping("/tutorial/categories/{id}")
    public ApiResult<Void> updateTutorialCategory(@PathVariable Long id, @RequestBody TutorialCategorySaveRequest request) {
        service.updateTutorialCategory(id, request);
        return ApiResult.ok(null);
    }

    @DeleteMapping("/tutorial/categories/{id}")
    public ApiResult<Void> deleteTutorialCategory(@PathVariable Long id) {
        service.deleteTutorialCategory(id);
        return ApiResult.ok(null);
    }

    @GetMapping("/tutorial/articles")
    public ApiResult<PageResponse<TutorialArticleResponse>> tutorialArticles(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Integer enabled) {
        return ApiResult.ok(service.tutorialArticlePage(page, pageSize, keyword, categoryId, enabled));
    }

    @PostMapping("/tutorial/articles")
    public ApiResult<Long> createTutorialArticle(@RequestBody TutorialArticleSaveRequest request) {
        return ApiResult.ok(service.createTutorialArticle(request));
    }

    @PutMapping("/tutorial/articles/{id}")
    public ApiResult<Void> updateTutorialArticle(@PathVariable Long id, @RequestBody TutorialArticleSaveRequest request) {
        service.updateTutorialArticle(id, request);
        return ApiResult.ok(null);
    }

    @PatchMapping("/tutorial/articles/{id}/enabled")
    public ApiResult<Void> updateTutorialArticleEnabled(@PathVariable Long id, @RequestBody Map<String, Integer> request) {
        service.updateTutorialArticleEnabled(id, request.get("enabled"));
        return ApiResult.ok(null);
    }

    @DeleteMapping("/tutorial/articles/{id}")
    public ApiResult<Void> deleteTutorialArticle(@PathVariable Long id) {
        service.deleteTutorialArticle(id);
        return ApiResult.ok(null);
    }

    @GetMapping("/article-channels")
    public ApiResult<java.util.List<ArticleChannelResponse>> articleChannels() {
        return ApiResult.ok(service.articleChannels(false));
    }

    @PostMapping("/article-channels")
    public ApiResult<Long> createArticleChannel(@RequestBody ArticleChannelSaveRequest request) {
        return ApiResult.ok(service.createArticleChannel(request));
    }

    @PutMapping("/article-channels/{id}")
    public ApiResult<Void> updateArticleChannel(@PathVariable Long id, @RequestBody ArticleChannelSaveRequest request) {
        service.updateArticleChannel(id, request);
        return ApiResult.ok(null);
    }

    @PatchMapping("/article-channels/{id}/enabled")
    public ApiResult<Void> updateArticleChannelEnabled(@PathVariable Long id, @RequestBody Map<String, Integer> request) {
        service.updateArticleChannelEnabled(id, request.get("enabled"));
        return ApiResult.ok(null);
    }

    @DeleteMapping("/article-channels/{id}")
    public ApiResult<Void> deleteArticleChannel(@PathVariable Long id) {
        service.deleteArticleChannel(id);
        return ApiResult.ok(null);
    }

    @GetMapping("/feedback")
    public ApiResult<PageResponse<FeedbackResponse>> feedback(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        return ApiResult.ok(service.feedbackPage(page, pageSize, keyword, status));
    }

    @PatchMapping("/feedback/{id}/status")
    public ApiResult<Void> updateFeedbackStatus(@PathVariable Long id, @RequestBody Map<String, String> request) {
        service.updateFeedbackStatus(id, request.get("status"));
        return ApiResult.ok(null);
    }

    @PostMapping("/feedback/batch-delete")
    public ApiResult<Void> deleteFeedback(@Valid @RequestBody BatchIdsRequest request) {
        service.deleteFeedback(request.getIds());
        return ApiResult.ok(null);
    }
}
