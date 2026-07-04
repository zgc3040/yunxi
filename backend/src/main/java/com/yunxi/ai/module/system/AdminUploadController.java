package com.yunxi.ai.module.system;

import com.yunxi.ai.common.api.ApiResult;
import org.springframework.http.MediaType;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/upload")
public class AdminUploadController {

    private static final long MAX_IMAGE_SIZE = 5L * 1024L * 1024L;

    @PostMapping(value = "/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResult<Map<String, String>> uploadImage(@RequestPart("file") MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            return ApiResult.fail(400, "请选择图片");
        }
        if (file.getSize() > MAX_IMAGE_SIZE) {
            return ApiResult.fail(400, "图片不能超过5MB");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            return ApiResult.fail(400, "只能上传图片文件");
        }

        String extension = StringUtils.getFilenameExtension(file.getOriginalFilename());
        if (!StringUtils.hasText(extension)) {
            extension = extensionFromContentType(contentType);
        }
        extension = extension.toLowerCase(Locale.ROOT);
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + extension;

        Path uploadDir = Paths.get(System.getProperty("user.dir"), "uploads", "images").toAbsolutePath().normalize();
        Files.createDirectories(uploadDir);
        Path target = uploadDir.resolve(filename).normalize();
        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, target, StandardCopyOption.REPLACE_EXISTING);
        }

        Map<String, String> response = new HashMap<String, String>();
        response.put("url", "/uploads/images/" + filename);
        return ApiResult.ok(response);
    }

    private String extensionFromContentType(String contentType) {
        if ("image/jpeg".equalsIgnoreCase(contentType)) {
            return "jpg";
        }
        if ("image/svg+xml".equalsIgnoreCase(contentType)) {
            return "svg";
        }
        if ("image/webp".equalsIgnoreCase(contentType)) {
            return "webp";
        }
        if ("image/gif".equalsIgnoreCase(contentType)) {
            return "gif";
        }
        return "png";
    }
}
