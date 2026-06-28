package com.yunxi.one.admin;

import com.yunxi.one.admin.BatchDeleteRequest;
import com.yunxi.one.auth.AuthStore;
import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.api.BusinessException;
import com.yunxi.one.common.model.PageQuery;
import com.yunxi.one.common.model.PageResult;
import com.yunxi.one.common.security.RequireAdmin;
import com.yunxi.one.common.security.UserContextHolder;
import com.yunxi.one.common.security.UserRole;
import com.yunxi.one.quota.QuotaService;
import com.yunxi.one.quota.dto.AdminUserQuotaView;
import com.yunxi.one.quota.dto.AdjustQuotaRequest;
import com.yunxi.one.quota.dto.QuotaAdjustLogView;
import com.yunxi.one.quota.dto.QuotaDeductLogView;
import com.yunxi.one.quota.dto.UpdateAdminUserRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/users")
@RequireAdmin
public class AdminUserController {

    private final QuotaService quotaService;
    private final AuthStore authStore;
    private final SensitiveAccessAuditService accessAuditService;

    public AdminUserController(QuotaService quotaService, AuthStore authStore,
                               SensitiveAccessAuditService accessAuditService) {
        this.quotaService = quotaService;
        this.authStore = authStore;
        this.accessAuditService = accessAuditService;
    }

    @GetMapping
    public ApiResponse<PageResult<AdminUserQuotaView>> listUsers(@Valid PageQuery query,
                                                                  @RequestParam(required = false) String keyword,
                                                                  HttpServletRequest request) {
        PageResult<AdminUserQuotaView> result = quotaService.listUserQuotas(query, keyword);
        accessAuditService.record(currentUserId(), "USER_LIST", request, Map.of(
                "page", query.getPage(), "pageSize", query.getPageSize(),
                "hasKeyword", keyword != null && !keyword.isBlank(), "returned", result.getItems().size()));
        return ApiResponse.ok(result);
    }

    @GetMapping("/{userId}")
    public ApiResponse<AdminUserQuotaView> getUser(@PathVariable Long userId, HttpServletRequest request) {
        AdminUserQuotaView user = quotaService.getAdminUser(userId);
        accessAuditService.record(currentUserId(), "USER_DETAIL", request, Map.of("targetUserId", userId));
        return ApiResponse.ok(user);
    }

    @PutMapping("/{userId}")
    public ApiResponse<AdminUserQuotaView> updateUser(@PathVariable Long userId,
                                                      @Valid @RequestBody UpdateAdminUserRequest request) {
        return ApiResponse.ok(quotaService.updateUser(userId, request.getPhone(), request.getNickname(),
                request.getStatus(), request.getMembershipEnabled(), request.getMembershipPlanId(),
                request.getMembershipExpireAt()));
    }

    @PostMapping("/{userId}/quota-adjustments")
    public ApiResponse<AdminUserQuotaView> adjustQuota(@PathVariable Long userId,
                                                       @Valid @RequestBody AdjustQuotaRequest request) {
        return ApiResponse.ok(quotaService.adjustQuota(userId, request.getDelta(), request.getReason(),
                currentUserId()));
    }

    @PostMapping("/{userId}/quota-clear")
    public ApiResponse<AdminUserQuotaView> clearQuota(@PathVariable Long userId) {
        return ApiResponse.ok(quotaService.clearQuota(userId, currentUserId()));
    }

    @DeleteMapping("/{userId}")
    public ApiResponse<Void> deleteUser(@PathVariable Long userId) {
        authStore.findUserById(userId)
                .filter(user -> user.getRole() == UserRole.USER)
                .orElseThrow(() -> new BusinessException(40402, "用户未找到"));
        authStore.deleteUser(userId);
        return ApiResponse.ok(null);
    }

    @GetMapping("/member-count")
    public ApiResponse<Map<String, Object>> countMembers() {
        return ApiResponse.ok(Map.of("count", quotaService.countActiveMembers()));
    }

    @GetMapping("/new-users-today")
    public ApiResponse<Map<String, Object>> countNewUsersToday() {
        return ApiResponse.ok(Map.of("count", quotaService.countNewUsersToday()));
    }

    @GetMapping("/quota-adjustments")
    public ApiResponse<PageResult<QuotaAdjustLogView>> listAdjustLogs(
            @Valid PageQuery query,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(quotaService.listAdjustLogs(query, userId, startDate, endDate, keyword));
    }

    @GetMapping("/quota-adjustments/stats")
    public ApiResponse<Map<String, Object>> adjustLogStats() {
        return ApiResponse.ok(quotaService.getAdjustLogStats());
    }

    @GetMapping("/quota-deductions")
    public ApiResponse<PageResult<QuotaDeductLogView>> listDeductLogs(
            @Valid PageQuery query,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        return ApiResponse.ok(quotaService.listDeductLogs(query, userId, startDate, endDate, keyword, status));
    }

    @GetMapping("/quota-deductions/stats")
    public ApiResponse<Map<String, Object>> deductLogStats() {
        return ApiResponse.ok(quotaService.getDeductLogStats());
    }

    @DeleteMapping("/quota-adjustments")
    public ApiResponse<Map<String, Object>> deleteAdjustLogs(@Valid @RequestBody BatchDeleteRequest request) {
        int deleted = quotaService.deleteAdjustLogs(request.getIds());
        return ApiResponse.ok(Map.of("deleted", deleted));
    }

    @DeleteMapping("/quota-deductions")
    public ApiResponse<Map<String, Object>> deleteDeductLogs(@Valid @RequestBody BatchDeleteRequest request) {
        int deleted = quotaService.deleteDeductLogs(request.getIds());
        return ApiResponse.ok(Map.of("deleted", deleted));
    }

    private Long currentUserId() {
        return UserContextHolder.get().map(user -> user.getUserId()).orElse(null);
    }
}
