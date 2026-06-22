package com.yunxi.one.admin.monitor;

import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.security.RequireAdmin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/chat-monitor")
@RequireAdmin
public class AdminChatMonitorController {

    private final ChatMonitorService chatMonitorService;

    public AdminChatMonitorController(ChatMonitorService chatMonitorService) {
        this.chatMonitorService = chatMonitorService;
    }

    @GetMapping("/stats")
    public ApiResponse<ChatMonitorService.ChatMonitorStats> getStats() {
        return ApiResponse.ok(chatMonitorService.getStats());
    }
}
