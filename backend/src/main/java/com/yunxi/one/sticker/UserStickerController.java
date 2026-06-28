package com.yunxi.one.sticker;

import com.yunxi.one.admin.sticker.StickerPackView;
import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.api.BusinessException;
import com.yunxi.one.common.security.UserContextHolder;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.io.IOException;

@RestController
@RequestMapping("/api/user/stickers")
public class UserStickerController {

    private final UserStickerService userStickerService;

    public UserStickerController(UserStickerService userStickerService) {
        this.userStickerService = userStickerService;
    }

    private Long currentUserId() {
        return UserContextHolder.get()
                .map(u -> u.getUserId())
                .orElseThrow(() -> new BusinessException(40001, "未登录"));
    }

    @GetMapping("/packs")
    public ApiResponse<List<StickerPackView>> listPacks() {
        return ApiResponse.ok(userStickerService.listUserPacks(currentUserId()));
    }

    /**
     * Get or create the user's default pack with all stickers. One-call endpoint for the frontend.
     */
    @GetMapping("/my-pack")
    public ApiResponse<Map<String, Object>> getMyPack() {
        Long uid = currentUserId();
        StickerPackView pack = userStickerService.getOrCreateDefaultPack(uid);
        List<Map<String, Object>> stickers = userStickerService.listStickers(uid, pack.getId());
        Long activePackId = userStickerService.getActivePackId(uid);
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("pack", pack);
        result.put("stickers", stickers);
        result.put("activePackId", activePackId);
        return ApiResponse.ok(result);
    }

    @PostMapping("/packs")
    public ApiResponse<StickerPackView> createPack(@RequestBody Map<String, String> body) {
        String name = body.getOrDefault("name", "").trim();
        if (name.isBlank()) {
            throw new BusinessException(40400, "集合名称不能为空");
        }
        return ApiResponse.ok(userStickerService.createPack(currentUserId(), name, body.get("description")));
    }

    @DeleteMapping("/packs/{packId}")
    public ApiResponse<Void> deletePack(@PathVariable Long packId) {
        userStickerService.deletePack(currentUserId(), packId);
        return ApiResponse.ok();
    }

    @GetMapping("/packs/{packId}/stickers")
    public ApiResponse<List<Map<String, Object>>> listStickers(@PathVariable Long packId) {
        return ApiResponse.ok(userStickerService.listStickers(currentUserId(), packId));
    }

    @PostMapping("/packs/{packId}/stickers")
    public ApiResponse<Map<String, Object>> uploadSticker(@PathVariable Long packId,
                                                           @RequestParam("file") MultipartFile file,
                                                           @RequestParam(value = "displayName", required = false) String displayName) {
        return ApiResponse.ok(userStickerService.uploadSticker(currentUserId(), packId, file, displayName));
    }

    @PatchMapping("/stickers/{stickerId}")
    public ApiResponse<Void> renameSticker(@PathVariable Long stickerId, @RequestBody Map<String, String> body) {
        String displayName = body.getOrDefault("displayName", "").trim();
        if (displayName.isBlank()) {
            throw new BusinessException(40400, "名称不能为空");
        }
        userStickerService.renameSticker(currentUserId(), stickerId, displayName);
        return ApiResponse.ok();
    }

    @DeleteMapping("/stickers/{stickerId}")
    public ApiResponse<Void> deleteSticker(@PathVariable Long stickerId) {
        userStickerService.deleteSticker(currentUserId(), stickerId);
        return ApiResponse.ok();
    }

    @GetMapping("/stickers/{stickerId}/image")
    public void getStickerImage(@PathVariable Long stickerId, HttpServletResponse response) throws IOException {
        var data = userStickerService.getStickerImage(currentUserId(), stickerId);
        if (data == null || data.imageData() == null || data.imageData().length == 0) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        response.setContentType(data.contentType());
        response.setContentLength(data.imageData().length);
        response.setHeader("Cache-Control", "private, no-store");
        response.setHeader("Content-Disposition", "inline");
        response.getOutputStream().write(data.imageData());
        response.getOutputStream().flush();
    }

    @PutMapping("/active-pack")
    public ApiResponse<Void> setActivePack(@RequestBody Map<String, Long> body) {
        userStickerService.setActivePack(currentUserId(), body.get("packId"));
        return ApiResponse.ok();
    }

    @GetMapping("/active-pack")
    public ApiResponse<Map<String, Object>> getActivePack() {
        Long activePackId = userStickerService.getActivePackId(currentUserId());
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("activePackId", activePackId);
        return ApiResponse.ok(result);
    }
}
