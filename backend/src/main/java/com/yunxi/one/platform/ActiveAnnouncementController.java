package com.yunxi.one.platform;

import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import com.yunxi.one.admin.platform.AnnouncementView;
import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.api.BusinessException;
import com.yunxi.one.common.security.UserContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/announcements")
public class ActiveAnnouncementController {
    private final AdminPlatformConfigService configService;

    public ActiveAnnouncementController(AdminPlatformConfigService configService) {
        this.configService = configService;
    }

    @GetMapping("/active")
    public ApiResponse<AnnouncementView> getActiveAnnouncement() {
        UserContextHolder.get()
                .orElseThrow(() -> new BusinessException(40001, "未登录"));
        return ApiResponse.ok(configService.getActiveAnnouncement());
    }
}
