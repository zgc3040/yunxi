package com.yunxi.one.role;

import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.api.BusinessException;
import com.yunxi.one.common.security.UploadedImageValidator;
import com.yunxi.one.common.security.UserContextHolder;
import com.yunxi.one.role.dto.CustomRoleRequest;
import com.yunxi.one.role.dto.CustomRoleEditView;
import com.yunxi.one.role.dto.RoleDetailView;
import com.yunxi.one.role.dto.RoleSummaryView;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/user/roles")
public class UserRoleController {

    private static final String AVATAR_DIR = System.getProperty("app.upload.avatar-dir",
            System.getProperty("user.dir") + "/uploads/avatars");
    private static final long MAX_AVATAR_BYTES = 2 * 1024 * 1024;

    private final RoleService roleService;

    public UserRoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    @GetMapping
    public ApiResponse<List<RoleSummaryView>> listRoles() {
        return ApiResponse.ok(roleService.listUserRoles(currentUserIdOrNull()));
    }

    @GetMapping("/my")
    public ApiResponse<List<RoleSummaryView>> listMyRoles() {
        return ApiResponse.ok(roleService.listMyRoles(requireUserId()));
    }

    @GetMapping("/{roleId}")
    public ApiResponse<RoleDetailView> getRole(@PathVariable String roleId) {
        return ApiResponse.ok(roleService.getUserRole(roleId, currentUserIdOrNull()));
    }

    @PostMapping("/custom")
    public ApiResponse<RoleDetailView> createCustomRole(@Valid @RequestBody CustomRoleRequest request) {
        return ApiResponse.ok(roleService.createCustomRole(request, requireUserId()));
    }

    @GetMapping("/custom/{roleId}")
    public ApiResponse<CustomRoleEditView> getCustomRoleForEdit(@PathVariable String roleId) {
        return ApiResponse.ok(roleService.getCustomRoleForEdit(roleId, requireUserId()));
    }

    @PutMapping("/custom/{roleId}")
    public ApiResponse<RoleDetailView> updateCustomRole(@PathVariable String roleId,
                                                        @Valid @RequestBody CustomRoleRequest request) {
        return ApiResponse.ok(roleService.updateCustomRole(roleId, request, requireUserId()));
    }

    @DeleteMapping("/custom/{roleId}")
    public ApiResponse<Void> deleteCustomRole(@PathVariable String roleId) {
        roleService.deleteCustomRole(roleId, requireUserId());
        return ApiResponse.ok();
    }

    @PostMapping("/avatar/upload")
    public ApiResponse<Map<String, String>> uploadAvatar(@RequestParam("file") MultipartFile file) {
        requireUserId();
        try {
            byte[] bytes = file.getBytes();
            UploadedImageValidator.validate(bytes, file.getContentType(), (int) MAX_AVATAR_BYTES);
            String ext = switch (file.getContentType().split(";")[0].trim().toLowerCase()) {
                case "image/png" -> ".png";
                case "image/jpeg" -> ".jpg";
                case "image/webp" -> ".webp";
                case "image/gif" -> ".gif";
                default -> ".png";
            };
            String filename = UUID.randomUUID().toString().replace("-", "") + ext;
            Path dir = Path.of(AVATAR_DIR);
            Files.createDirectories(dir);
            Files.write(dir.resolve(filename), bytes);
            String url = "/uploads/avatars/" + filename;
            return ApiResponse.ok(Map.of("url", url));
        } catch (IOException e) {
            throw new BusinessException(50010, "头像上传失败");
        }
    }

    private Long currentUserIdOrNull() {
        return UserContextHolder.get().map(user -> user.getUserId()).orElse(null);
    }

    private Long requireUserId() {
        return UserContextHolder.get()
                .map(user -> user.getUserId())
                .orElseThrow(() -> new com.yunxi.one.common.api.BusinessException(40001, "未登录"));
    }
}
