package com.yunxi.one.admin;

import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.security.RequireAdmin;
import com.yunxi.one.platform.MailService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/mail")
@RequireAdmin
public class AdminMailController {

    private final MailService mailService;

    public AdminMailController(MailService mailService) {
        this.mailService = mailService;
    }

    @PostMapping("/test-send")
    public ApiResponse<Void> testSend() {
        String error = mailService.testSendSync();
        if (error == null) {
            return ApiResponse.ok();
        }
        return ApiResponse.error(40001, error);
    }
}
