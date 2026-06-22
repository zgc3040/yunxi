package com.yunxi.one.admin;

import com.yunxi.one.chat.ConversationContextService;
import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.api.BusinessException;
import com.yunxi.one.common.model.PageQuery;
import com.yunxi.one.common.model.PageResult;
import com.yunxi.one.common.security.RequireAdmin;
import com.yunxi.one.common.security.UploadedImageValidator;
import com.yunxi.one.common.security.UserContextHolder;
import com.yunxi.one.role.RoleService;
import com.yunxi.one.role.dto.AdminRoleView;
import com.yunxi.one.role.dto.ReviewRoleRequest;
import com.yunxi.one.role.dto.SaveRoleRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/roles")
@RequireAdmin
public class AdminRoleController {

    private static final String AVATAR_DIR = System.getProperty("app.upload.avatar-dir",
            System.getProperty("user.dir") + "/uploads/avatars");
    private static final long MAX_AVATAR_BYTES = 2 * 1024 * 1024;

    private final RoleService roleService;
    private final ConversationContextService contextService;

    public AdminRoleController(RoleService roleService, ConversationContextService contextService) {
        this.roleService = roleService;
        this.contextService = contextService;
    }

    @GetMapping
    public ApiResponse<PageResult<AdminRoleView>> listRoles(@Valid PageQuery query) {
        return ApiResponse.ok(roleService.listAdminRoles(query));
    }

    @GetMapping("/reviews")
    public ApiResponse<PageResult<AdminRoleView>> listPendingReviews(@Valid PageQuery query,
                                                                     @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(roleService.listPendingReviewRoles(query, keyword));
    }

    @PostMapping
    public ApiResponse<AdminRoleView> createRole(@Valid @RequestBody SaveRoleRequest request) {
        return ApiResponse.ok(roleService.createPlatformRole(request, currentUserId()));
    }

    @PutMapping("/{roleId}")
    public ApiResponse<AdminRoleView> updateRole(@PathVariable Long roleId,
                                                 @Valid @RequestBody SaveRoleRequest request) {
        return ApiResponse.ok(roleService.updatePlatformRole(roleId, request, currentUserId()));
    }

    @PutMapping("/{roleId}/status")
    public ApiResponse<AdminRoleView> updateStatus(@PathVariable Long roleId,
                                                   @RequestParam boolean enabled) {
        return ApiResponse.ok(roleService.updateRoleStatus(roleId, enabled));
    }

    @DeleteMapping("/{roleId}")
    public ApiResponse<Void> deleteRole(@PathVariable Long roleId) {
        roleService.deleteAdminRole(roleId);
        return ApiResponse.ok();
    }

    @PostMapping("/{roleId}/review")
    public ApiResponse<AdminRoleView> reviewRole(@PathVariable Long roleId,
                                                 @Valid @RequestBody ReviewRoleRequest request) {
        return ApiResponse.ok(roleService.reviewCustomRole(roleId, request, currentUserId()));
    }

    @PostMapping("/{roleId}/context/clear")
    public ApiResponse<Map<String, Object>> clearRoleContext(@PathVariable Long roleId) {
        Long userId = currentUserId();
        contextService.clearContext(userId, roleId);
        return ApiResponse.ok(Map.of("userId", userId, "roleId", roleId, "cleared", true));
    }

    @PostMapping("/avatar/upload")
    public ApiResponse<Map<String, String>> uploadAvatar(@RequestParam("file") MultipartFile file) {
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

    private Long currentUserId() {
        return UserContextHolder.get()
                .map(user -> user.getUserId())
                .orElse(null);
    }
}
