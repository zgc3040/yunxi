package com.yunxi.one.bind;

import com.yunxi.one.bind.dto.BindQrCodeResponse;
import com.yunxi.one.bind.dto.BindStatusResponse;
import com.yunxi.one.bind.dto.CreateBindQrCodeRequest;
import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.api.BusinessException;
import com.yunxi.one.common.security.UserContextHolder;
import com.yunxi.one.role.RoleService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user/bind")
public class UserBindController {

    private final BindService bindService;
    private final RoleService roleService;

    public UserBindController(BindService bindService, RoleService roleService) {
        this.bindService = bindService;
        this.roleService = roleService;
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

    private Long requireUserId() {
        return UserContextHolder.get()
                .map(user -> user.getUserId())
                .orElseThrow(() -> new BusinessException(40001, "未登录"));
    }
}
