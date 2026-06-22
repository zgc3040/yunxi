package com.yunxi.one.common.security;

import com.yunxi.one.common.api.BusinessException;

import java.util.Locale;
import java.util.Map;

public final class UploadedImageValidator {
    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            "image/png", "png",
            "image/jpeg", "jpeg",
            "image/webp", "webp",
            "image/gif", "gif");

    private UploadedImageValidator() {
    }

    public static String validate(byte[] bytes, String declaredContentType, int maxBytes) {
        String contentType = declaredContentType == null
                ? ""
                : declaredContentType.split(";", 2)[0].trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED_TYPES.containsKey(contentType)) {
            throw new BusinessException(40482, "仅支持 PNG、JPEG、WebP 或 GIF 图片");
        }
        if (bytes == null || bytes.length == 0 || bytes.length > maxBytes) {
            throw new BusinessException(40483, "图片为空或大小超过 2MB");
        }
        String detectedType = detect(bytes);
        if (!ALLOWED_TYPES.get(contentType).equals(detectedType)) {
            throw new BusinessException(40482, "图片内容与文件类型不匹配");
        }
        return contentType;
    }

    private static String detect(byte[] bytes) {
        if (bytes.length >= 8 && (bytes[0] & 0xff) == 0x89 && bytes[1] == 0x50
                && bytes[2] == 0x4e && bytes[3] == 0x47 && bytes[4] == 0x0d && bytes[5] == 0x0a
                && bytes[6] == 0x1a && bytes[7] == 0x0a) {
            return "png";
        }
        if (bytes.length >= 3 && (bytes[0] & 0xff) == 0xff && (bytes[1] & 0xff) == 0xd8
                && (bytes[2] & 0xff) == 0xff) {
            return "jpeg";
        }
        if (bytes.length >= 12 && matches(bytes, 0, "RIFF") && matches(bytes, 8, "WEBP")) {
            return "webp";
        }
        if (bytes.length >= 6 && (matches(bytes, 0, "GIF87a") || matches(bytes, 0, "GIF89a"))) {
            return "gif";
        }
        return "";
    }

    private static boolean matches(byte[] bytes, int offset, String marker) {
        for (int index = 0; index < marker.length(); index++) {
            if (bytes[offset + index] != (byte) marker.charAt(index)) {
                return false;
            }
        }
        return true;
    }
}
