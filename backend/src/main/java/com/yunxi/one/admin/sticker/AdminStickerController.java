package com.yunxi.one.admin.sticker;

import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.security.RequireAdmin;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/admin/stickers")
@RequireAdmin
public class AdminStickerController {

    private final AdminStickerService stickerService;

    public AdminStickerController(AdminStickerService stickerService) {
        this.stickerService = stickerService;
    }

    @GetMapping
    public ApiResponse<List<StickerView>> listStickers(@RequestParam(required = false) Long packId) {
        if (packId != null) {
            return ApiResponse.ok(stickerService.listByPack(packId));
        }
        return ApiResponse.ok(stickerService.listAll());
    }

    @GetMapping("/{id}")
    public ApiResponse<StickerView> getSticker(@PathVariable Long id) {
        return ApiResponse.ok(stickerService.findById(id));
    }

    @GetMapping("/{id}/image")
    public void getStickerImage(@PathVariable Long id, HttpServletResponse response) throws IOException {
        AdminStickerService.StickerImageData data = stickerService.getImageData(id);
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

    @PostMapping
    public ApiResponse<StickerView> createSticker(@Valid @RequestBody SaveStickerRequest request) {
        return ApiResponse.ok(stickerService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<StickerView> updateSticker(@PathVariable Long id,
                                                   @Valid @RequestBody SaveStickerRequest request) {
        return ApiResponse.ok(stickerService.update(id, request));
    }

    @PostMapping("/{id}/image")
    public ApiResponse<StickerView> uploadImage(@PathVariable Long id,
                                                 @RequestParam("file") MultipartFile file) {
        return ApiResponse.ok(stickerService.uploadImage(id, file));
    }

    @PutMapping("/{id}/enabled")
    public ApiResponse<Void> updateEnabled(@PathVariable Long id, @RequestBody UpdateStickerStatusRequest request) {
        stickerService.updateEnabled(id, request.getEnabled());
        return ApiResponse.ok();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteSticker(@PathVariable Long id) {
        stickerService.delete(id);
        return ApiResponse.ok();
    }
}
