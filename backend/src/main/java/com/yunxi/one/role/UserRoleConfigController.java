package com.yunxi.one.role;

import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.api.BusinessException;
import com.yunxi.one.common.security.UserContextHolder;
import com.yunxi.one.role.domain.UserRoleConfig;
import com.yunxi.one.role.dto.UserRoleConfigRequest;
import com.yunxi.one.role.dto.UserRoleConfigView;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user/roles/{roleKey}/custom-config")
public class UserRoleConfigController {

    private final UserRoleConfigService userRoleConfigService;
    private final RoleService roleService;

    public UserRoleConfigController(UserRoleConfigService userRoleConfigService, RoleService roleService) {
        this.userRoleConfigService = userRoleConfigService;
        this.roleService = roleService;
    }

    @GetMapping
    public ApiResponse<UserRoleConfigView> getCustomConfig(@PathVariable String roleKey) {
        Long userId = requireUserId();
        Long roleId = roleService.resolveUserRoleId(roleKey, userId);
        UserRoleConfig config = userRoleConfigService.getCustomConfig(userId, roleId);
        return ApiResponse.ok(UserRoleConfigView.from(config, roleId));
    }

    @PutMapping
    public ApiResponse<UserRoleConfigView> saveCustomConfig(@PathVariable String roleKey,
                                                            @RequestBody UserRoleConfigRequest request) {
        Long userId = requireUserId();
        Long roleId = roleService.resolveUserRoleId(roleKey, userId);
        userRoleConfigService.saveCustomConfig(userId, roleId,
                request.getCustomSystemPrompt(), request.getCustomCharacterConfig());
        UserRoleConfig config = userRoleConfigService.getCustomConfig(userId, roleId);
        return ApiResponse.ok(UserRoleConfigView.from(config, roleId));
    }

    @DeleteMapping
    public ApiResponse<Void> deleteCustomConfig(@PathVariable String roleKey) {
        Long userId = requireUserId();
        Long roleId = roleService.resolveUserRoleId(roleKey, userId);
        userRoleConfigService.deleteCustomConfig(userId, roleId);
        return ApiResponse.ok();
    }

    private Long requireUserId() {
        return UserContextHolder.get()
                .map(user -> user.getUserId())
                .orElseThrow(() -> new BusinessException(40001, "未登录"));
    }
}
