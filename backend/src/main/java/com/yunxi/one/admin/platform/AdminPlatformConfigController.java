package com.yunxi.one.admin.platform;

import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.security.RequireAdmin;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/platform")
@RequireAdmin
public class AdminPlatformConfigController {
    private final AdminPlatformConfigService configService;

    public AdminPlatformConfigController(AdminPlatformConfigService configService) {
        this.configService = configService;
    }

    @GetMapping("/configs/{groupKey}")
    public ApiResponse<List<PlatformConfigView>> listConfigs(@PathVariable String groupKey) {
        return ApiResponse.ok(configService.listConfigs(groupKey));
    }

    @PutMapping("/configs/{groupKey}")
    public ApiResponse<List<PlatformConfigView>> saveConfigs(@PathVariable String groupKey,
                                                             @Valid @RequestBody List<SaveConfigRequest> requests) {
        return ApiResponse.ok(configService.saveConfigs(groupKey, requests));
    }

    @GetMapping("/announcements")
    public ApiResponse<List<AnnouncementView>> listAnnouncements() {
        return ApiResponse.ok(configService.listAnnouncements());
    }

    @PostMapping("/announcements")
    public ApiResponse<AnnouncementView> createAnnouncement(@Valid @RequestBody SaveAnnouncementRequest request) {
        return ApiResponse.ok(configService.createAnnouncement(request));
    }

    @PutMapping("/announcements/{id}")
    public ApiResponse<AnnouncementView> updateAnnouncement(@PathVariable Long id,
                                                            @Valid @RequestBody SaveAnnouncementRequest request) {
        return ApiResponse.ok(configService.updateAnnouncement(id, request));
    }

    @PutMapping("/announcements/{id}/enabled")
    public ApiResponse<AnnouncementView> updateAnnouncementEnabled(@PathVariable Long id,
                                                                   @RequestBody SaveAnnouncementStatusRequest request) {
        return ApiResponse.ok(configService.updateAnnouncementEnabled(id, request.getEnabled()));
    }

    @DeleteMapping("/announcements/{id}")
    public ApiResponse<Void> deleteAnnouncement(@PathVariable Long id) {
        configService.deleteAnnouncement(id);
        return ApiResponse.ok();
    }
}
