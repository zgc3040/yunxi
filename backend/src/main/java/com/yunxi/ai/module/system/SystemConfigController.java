package com.yunxi.ai.module.system;

import com.yunxi.ai.common.api.ApiResult;
import com.yunxi.ai.module.generation.dto.PageResponse;
import com.yunxi.ai.module.system.dto.AnnouncementResponse;
import com.yunxi.ai.module.system.dto.ArticleChannelResponse;
import com.yunxi.ai.module.system.dto.ContentPageResponse;
import com.yunxi.ai.module.system.dto.CustomerServiceConfigResponse;
import com.yunxi.ai.module.system.dto.FeedbackSubmitRequest;
import com.yunxi.ai.module.system.dto.TutorialArticleResponse;
import com.yunxi.ai.module.system.dto.TutorialCategoryResponse;
import com.yunxi.ai.module.system.dto.UiIconConfigResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api")
public class SystemConfigController {

    private final SystemConfigService service;

    public SystemConfigController(SystemConfigService service) {
        this.service = service;
    }

    @GetMapping("/content/{code}")
    public ApiResult<ContentPageResponse> content(@PathVariable String code) {
        return ApiResult.ok(service.content(code));
    }

    @GetMapping("/support/customer-service")
    public ApiResult<CustomerServiceConfigResponse> customerServiceConfig() {
        return ApiResult.ok(service.customerServiceConfig());
    }

    @GetMapping("/settings/ui-icons")
    public ApiResult<UiIconConfigResponse> uiIconConfig() {
        return ApiResult.ok(service.uiIconConfig());
    }

    @GetMapping("/announcements/active")
    public ApiResult<AnnouncementResponse> activeAnnouncement() {
        return ApiResult.ok(service.activeAnnouncement());
    }

    @GetMapping("/tutorial/categories")
    public ApiResult<List<TutorialCategoryResponse>> tutorialCategories() {
        return ApiResult.ok(service.tutorialCategories(true));
    }

    @GetMapping("/tutorial/articles")
    public ApiResult<PageResponse<TutorialArticleResponse>> tutorialArticles(
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "1") int page,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "20") int pageSize,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String keyword,
            @org.springframework.web.bind.annotation.RequestParam(required = false) Long categoryId) {
        return ApiResult.ok(service.tutorialArticlePage(page, pageSize, keyword, categoryId, 1));
    }

    @GetMapping("/tutorial/articles/{id}")
    public ApiResult<TutorialArticleResponse> tutorialArticle(@PathVariable Long id) {
        return ApiResult.ok(service.tutorialArticleDetail(id));
    }

    @GetMapping("/article-channels")
    public ApiResult<List<ArticleChannelResponse>> articleChannels() {
        return ApiResult.ok(service.articleChannels(true));
    }

    @PostMapping("/feedback")
    public ApiResult<Long> submitFeedback(@RequestHeader(value = "Authorization", required = false) String authorization,
                                          @Valid @RequestBody FeedbackSubmitRequest request) {
        return ApiResult.ok(service.submitFeedback(authorization, request));
    }
}
