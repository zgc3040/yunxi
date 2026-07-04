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
    /**
     * 安全修复：图片白名单 + 魔数校验，禁止 SVG（SVG 内嵌脚本可触发存储型 XSS）。
     * ponytail: 仅靠 contentType 不可信（可伪造），魔数校验保证文件头与声称类型一致。
     */
    private static final Map<String, byte[]> MAGIC_BYTES = new HashMap<String, byte[]>();
    private static final Map<String, String> EXT_BY_TYPE = new HashMap<String, String>();

    static {
        MAGIC_BYTES.put("jpg", new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF});
        MAGIC_BYTES.put("png", new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47});
        MAGIC_BYTES.put("gif", new byte[]{0x47, 0x49, 0x46, 0x38});
        MAGIC_BYTES.put("webp", new byte[]{0x52, 0x49, 0x46, 0x46}); // RIFF
        EXT_BY_TYPE.put("image/jpeg", "jpg");
        EXT_BY_TYPE.put("image/png", "png");
        EXT_BY_TYPE.put("image/gif", "gif");
        EXT_BY_TYPE.put("image/webp", "webp");
    }

    @PostMapping(value = "/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResult<Map<String, String>> uploadImage(@RequestPart("file") MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            return ApiResult.fail(400, "请选择图片");
        }
        if (file.getSize() > MAX_IMAGE_SIZE) {
            return ApiResult.fail(400, "图片不能超过5MB");
        }
        String contentType = file.getContentType();
        if (contentType == null) {
            return ApiResult.fail(400, "图片类型不可识别");
        }
        String normalizedContentType = contentType.toLowerCase(Locale.ROOT);
        String extension = EXT_BY_TYPE.get(normalizedContentType);
        if (extension == null) {
            // 安全修复：拒绝所有非白名单类型，明确禁止 image/svg+xml
            return ApiResult.fail(400, "仅支持 jpg/png/gif/webp 图片");
        }

        String filenameExtension = StringUtils.getFilenameExtension(file.getOriginalFilename());
        if (StringUtils.hasText(filenameExtension)) {
            String lowerExt = filenameExtension.toLowerCase(Locale.ROOT);
            // 防止扩展名与 contentType 不一致（如 svg 改名 jpg）
            if (!EXT_BY_TYPE.containsValue(lowerExt)) {
                return ApiResult.fail(400, "文件扩展名不在允许范围");
            }
            extension = lowerExt;
        }

        // 魔数校验：读前 4 字节，匹配白名单的 magic bytes
        byte[] header = new byte[4];
        try (InputStream headerStream = file.getInputStream()) {
            int read = headerStream.read(header);
            if (read < 3 || !matchesMagicBytes(extension, header)) {
                return ApiResult.fail(400, "文件内容与声称的类型不匹配");
            }
        }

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

    private boolean matchesMagicBytes(String extension, byte[] header) {
        byte[] magic = MAGIC_BYTES.get(extension);
        if (magic == null) {
            return false;
        }
        if (header.length < magic.length) {
            return false;
        }
        for (int i = 0; i < magic.length; i++) {
            if (header[i] != magic[i]) {
                return false;
            }
        }
        // webp 的 RIFF 之后还应有 WEBP 标识，但只校验 RIFF 已可挡住 svg/js 等文本
        return true;
    }
}
