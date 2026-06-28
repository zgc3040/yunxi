package com.yunxi.one.bind;

import com.yunxi.one.bind.dto.BindQrCodeResponse;
import com.yunxi.one.bind.dto.BindStatusResponse;
import com.yunxi.one.bind.dto.CreateBindQrCodeRequest;
import com.yunxi.one.chat.ConversationContextService;
import com.yunxi.one.chat.MemoryRepository;
import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.api.BusinessException;
import com.yunxi.one.common.security.UserContextHolder;
import com.yunxi.one.role.RoleService;
import com.yunxi.one.wechat.ilink.WechatILinkPollingManager;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/user/bind")
public class UserBindController {

    private final BindService bindService;
    private final RoleService roleService;
    private final BindStore bindStore;
    private final ConversationContextService contextService;
    private final MemoryRepository memoryRepository;
    private final WechatILinkPollingManager pollingManager;

    public UserBindController(BindService bindService, RoleService roleService,
                               BindStore bindStore, ConversationContextService contextService,
                               MemoryRepository memoryRepository,
                               WechatILinkPollingManager pollingManager) {
        this.bindService = bindService;
        this.roleService = roleService;
        this.bindStore = bindStore;
        this.contextService = contextService;
        this.memoryRepository = memoryRepository;
        this.pollingManager = pollingManager;
    }

    @PostMapping("/qrcode")
    public ApiResponse<BindQrCodeResponse> createQrCode(@Valid @RequestBody CreateBindQrCodeRequest request) {
        Long userId = requireUserId();
        Long roleId = roleService.resolveUserRoleId(request.getRoleKey(), userId);
        return ApiResponse.ok(bindService.createQrCode(userId, roleId));
    }

    @GetMapping("/status")
    public ApiResponse<BindStatusResponse> getStatus(@RequestParam String sceneId) {
        return ApiResponse.ok(bindService.getStatus(requireUserId(), sceneId));
    }

    @DeleteMapping
    public ApiResponse<Map<String, Object>> unbind() {
        Long userId = requireUserId();
        // Find all active accounts before unbinding to stop polling
        List<BindStore.WechatILinkAccount> accounts = bindStore.findActiveAccountsByUserId(userId);
        for (BindStore.WechatILinkAccount account : accounts) {
            // Stop polling for this account
            try { pollingManager.stopAccount(account.accountId()); } catch (Exception ignored) {}
            // Clear conversation context from Redis
            contextService.clearContext(userId, account.roleId());
            // Delete long-term memories from MySQL
            memoryRepository.deleteMemories(userId, account.roleId());
        }
        // Deactivate all bind records
        bindStore.unbind(userId);
        return ApiResponse.ok(Map.of("userId", userId, "unbound", true, "accountsCleared", accounts.size()));
    }

    private Long requireUserId() {
        return UserContextHolder.get()
                .map(user -> user.getUserId())
                .orElseThrow(() -> new BusinessException(40001, "未登录"));
    }
}
