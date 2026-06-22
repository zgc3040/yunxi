package com.yunxi.one.admin.sticker;

import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.security.RequireAdmin;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/sticker-packs")
@RequireAdmin
public class AdminStickerPackController {

    private final AdminStickerPackService packService;

    public AdminStickerPackController(AdminStickerPackService packService) {
        this.packService = packService;
    }

    @GetMapping
    public ApiResponse<List<StickerPackView>> listPacks() {
        return ApiResponse.ok(packService.listAll());
    }

    @GetMapping("/{id}")
    public ApiResponse<StickerPackView> getPack(@PathVariable Long id) {
        return ApiResponse.ok(packService.findById(id));
    }

    @GetMapping("/{id}/cover")
    public void getCover(@PathVariable Long id, HttpServletResponse response) throws IOException {
        byte[] data = packService.getCoverData(id);
        if (data == null || data.length == 0) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        response.setContentType(packService.getCoverContentType(id));
        response.setContentLength(data.length);
        response.setHeader("Cache-Control", "public, max-age=86400");
        response.getOutputStream().write(data);
        response.getOutputStream().flush();
    }

    @PostMapping
    public ApiResponse<StickerPackView> createPack(@Valid @RequestBody SaveStickerPackRequest request) {
        return ApiResponse.ok(packService.create(request));
    }

    @PostMapping("/import-zip")
    public ApiResponse<Map<String, Object>> importZip(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "packName", required = false) String packName) {
        return ApiResponse.ok(packService.importZip(file, packName));
    }

    @PutMapping("/{id}")
    public ApiResponse<StickerPackView> updatePack(@PathVariable Long id,
                                                    @Valid @RequestBody SaveStickerPackRequest request) {
        return ApiResponse.ok(packService.update(id, request));
    }

    @PostMapping("/{id}/cover")
    public ApiResponse<StickerPackView> uploadCover(@PathVariable Long id,
                                                     @RequestParam("file") MultipartFile file) {
        return ApiResponse.ok(packService.uploadCover(id, file));
    }

    @PutMapping("/{id}/enabled")
    public ApiResponse<Void> updateEnabled(@PathVariable Long id, @RequestBody UpdateStickerStatusRequest request) {
        packService.updateEnabled(id, request.getEnabled());
        return ApiResponse.ok();
    }

    @PutMapping("/{id}/user-visible")
    public ApiResponse<Void> updateUserVisible(@PathVariable Long id, @RequestBody UpdateStickerStatusRequest request) {
        packService.updateUserVisible(id, request.getEnabled());
        return ApiResponse.ok();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deletePack(@PathVariable Long id) {
        packService.delete(id);
        return ApiResponse.ok();
    }
}
