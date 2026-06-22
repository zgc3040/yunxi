package com.yunxi.one.platform;

import com.yunxi.one.admin.platform.HomeCardService;
import com.yunxi.one.admin.platform.HomeCardView;
import com.yunxi.one.common.api.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/public/content")
public class PublicContentController {
    private final PublicContentService contentService;
    private final HomeCardService homeCardService;

    public PublicContentController(PublicContentService contentService, HomeCardService homeCardService) {
        this.contentService = contentService;
        this.homeCardService = homeCardService;
    }

    @GetMapping("/{type}")
    public ApiResponse<PublicContentView> getContent(@PathVariable String type) {
        return ApiResponse.ok(contentService.getContent(type));
    }

    @GetMapping("/config/{configKey}")
    public ApiResponse<String> getConfigValue(@PathVariable String configKey) {
        return ApiResponse.ok(contentService.getConfigValue(configKey));
    }

    @GetMapping("/customer-service")
    public ApiResponse<CustomerServiceView> getCustomerService() {
        return ApiResponse.ok(contentService.getCustomerService());
    }

    @GetMapping("/home-cards")
    public ApiResponse<List<HomeCardView>> getHomeCards() {
        return ApiResponse.ok(homeCardService.listEnabled());
    }
}
