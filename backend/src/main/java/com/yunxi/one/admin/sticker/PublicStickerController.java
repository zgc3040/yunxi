package com.yunxi.one.admin.sticker;

import com.yunxi.one.common.api.ApiResponse;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/public/stickers")
public class PublicStickerController {

    private final AdminStickerPackService packService;
    private final AdminStickerService stickerService;

    public PublicStickerController(AdminStickerPackService packService, AdminStickerService stickerService) {
        this.packService = packService;
        this.stickerService = stickerService;
    }

    @GetMapping("/packs")
    public ApiResponse<List<StickerPackView>> listVisiblePacks() {
        return ApiResponse.ok(packService.listVisibleForUser());
    }

    @GetMapping("/packs/{packId}")
    public ApiResponse<List<Map<String, Object>>> listStickersInPack(@PathVariable Long packId) {
        return ApiResponse.ok(packService.getVisibleStickersInPack(packId));
    }

    @GetMapping("/packs/{packId}/cover")
    public void getPackCover(@PathVariable Long packId, HttpServletResponse response) throws IOException {
        byte[] data = packService.getPublicCoverData(packId);
        if (data == null || data.length == 0) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        response.setContentType(packService.getPublicCoverContentType(packId));
        response.setContentLength(data.length);
        response.setHeader("Cache-Control", "public, max-age=86400");
        response.getOutputStream().write(data);
        response.getOutputStream().flush();
    }

    @GetMapping("/{stickerId}/image")
    public void getStickerImage(@PathVariable Long stickerId, HttpServletResponse response) throws IOException {
        AdminStickerService.StickerImageData data = stickerService.getImageDataById(stickerId);
        if (data == null || data.imageData() == null || data.imageData().length == 0) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        response.setContentType(data.contentType());
        response.setContentLength(data.imageData().length);
        response.setHeader("Cache-Control", "public, max-age=86400");
        response.getOutputStream().write(data.imageData());
        response.getOutputStream().flush();
    }
}
