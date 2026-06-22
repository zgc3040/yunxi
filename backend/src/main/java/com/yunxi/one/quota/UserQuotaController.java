package com.yunxi.one.quota;

import com.yunxi.one.auth.dto.QuotaView;
import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.api.BusinessException;
import com.yunxi.one.common.model.PageQuery;
import com.yunxi.one.common.model.PageResult;
import com.yunxi.one.common.security.UserContextHolder;
import com.yunxi.one.quota.dto.QuotaDeductLogView;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user/quota")
public class UserQuotaController {

    private final QuotaService quotaService;

    public UserQuotaController(QuotaService quotaService) {
        this.quotaService = quotaService;
    }

    @GetMapping
    public ApiResponse<QuotaView> getQuota() {
        Long userId = UserContextHolder.get()
                .map(user -> user.getUserId())
                .orElseThrow(() -> new BusinessException(40001, "未登录"));
        return ApiResponse.ok(quotaService.getUserQuota(userId));
    }

    @GetMapping("/deduct-logs")
    public ApiResponse<PageResult<QuotaDeductLogView>> listMyDeductLogs(PageQuery query) {
        Long userId = UserContextHolder.get()
                .map(user -> user.getUserId())
                .orElseThrow(() -> new BusinessException(40001, "未登录"));
        return ApiResponse.ok(quotaService.listUserDeductLogs(userId, query));
    }
}
