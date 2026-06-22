package com.yunxi.one.admin.audit;

import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import com.yunxi.one.common.util.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class ContentAuditService {

    private static final Logger log = LoggerFactory.getLogger(ContentAuditService.class);
    private final JdbcTemplate jdbcTemplate;
    private final AdminPlatformConfigService platformConfigService;

    // Cached sensitive words, refreshed every 60 seconds
    private volatile Set<String> sensitiveWords = Set.of();
    private volatile Map<String, String> wordCategories = Map.of();
    private final AtomicLong lastRefresh = new AtomicLong(0);
    private static final long REFRESH_INTERVAL_MS = 60_000;

    public ContentAuditService(JdbcTemplate jdbcTemplate, AdminPlatformConfigService platformConfigService) {
        this.jdbcTemplate = jdbcTemplate;
        this.platformConfigService = platformConfigService;
    }

    // ==================== Audit Entry Points ====================

    public AuditResult auditText(String text, Long userId, String openid, String contentType) {
        boolean enabled = isAuditEnabled();
        boolean textEnabled = isTextAuditEnabled();
        if (!enabled || !textEnabled || text == null || text.isBlank()) {
            return AuditResult.pass();
        }
        refreshWordsIfNeeded();

        List<String> matched = new ArrayList<>();
        String lower = text.toLowerCase();
        for (String word : sensitiveWords) {
            if (lower.contains(word.toLowerCase())) {
                matched.add(word);
            }
        }

        if (!matched.isEmpty()) {
            String category = matched.stream()
                    .map(w -> wordCategories.getOrDefault(w, "general"))
                    .distinct()
                    .reduce((a, b) -> a + "," + b)
                    .orElse("general");
            String detail = "匹配敏感词: " + String.join(", ", matched);
            log.warn("Content audit BLOCK userId={}, type={}, words={}", userId, contentType, matched);

            AuditResult result = AuditResult.block("sensitive_word", detail);
            saveAuditLog(userId, openid, contentType, StringUtils.truncate(text, 500), result, null);
            return result;
        }

        return AuditResult.pass();
    }

    public AuditResult auditImage(byte[] imageBytes, Long userId, String openid) {
        if (!isAuditEnabled() || !isImageAuditEnabled() || imageBytes == null || imageBytes.length == 0) {
            return AuditResult.pass();
        }

        String mediaPath = saveMediaFile(imageBytes, userId, "image");

        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(imageBytes));
            if (image == null) {
                return AuditResult.pass();
            }

            double skinRatio = calculateSkinRatio(image);
            int width = image.getWidth();
            int height = image.getHeight();

            // NSFW detection heuristic:
            // High skin ratio + large image = likely NSFW
            // Threshold: >60% skin tone pixels in a reasonably sized image
            if (skinRatio > 0.60 && width > 200 && height > 200) {
                String detail = String.format("疑似不当图片: 肤色比例=%.1f%%, 尺寸=%dx%d",
                        skinRatio * 100, width, height);
                log.warn("Image audit WARN userId={}, skinRatio={}", userId, skinRatio);

                AuditResult result = AuditResult.warn("nsfw", detail);
                saveAuditLog(userId, openid, "image", detail, result, mediaPath);
                return result;
            }

            // Very high skin ratio = likely explicit
            if (skinRatio > 0.80 && width > 100 && height > 100) {
                String detail = String.format("疑似色情图片: 肤色比例=%.1f%%, 尺寸=%dx%d",
                        skinRatio * 100, width, height);
                log.warn("Image audit BLOCK userId={}, skinRatio={}", userId, skinRatio);

                AuditResult result = AuditResult.block("nsfw", detail);
                saveAuditLog(userId, openid, "image", detail, result, mediaPath);
                return result;
            }

        } catch (Exception e) {
            log.warn("Image audit failed: {}", e.getMessage());
        }

        saveAuditLog(userId, openid, "image", null, AuditResult.pass(), mediaPath);
        return AuditResult.pass();
    }

    public AuditResult auditAiResponse(String response, Long userId, String openid) {
        if (!isAuditEnabled() || !isAiResponseAuditEnabled() || response == null || response.isBlank()) {
            return AuditResult.pass();
        }
        // Check AI response against sensitive words
        AuditResult result = auditText(response, userId, openid, "ai_response");
        return result;
    }

    // ==================== Violation Management ====================

    public int getViolationCount(Long userId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM content_audit_log WHERE user_id = ? AND audit_result IN ('warn', 'block')",
                Integer.class, userId);
        return count == null ? 0 : count;
    }

    public int getRecentViolationCount(Long userId, int hours) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM content_audit_log WHERE user_id = ? AND audit_result IN ('warn', 'block') AND created_at > DATE_SUB(NOW(3), INTERVAL ? HOUR)",
                Integer.class, userId, hours);
        return count == null ? 0 : count;
    }

    public boolean checkAndAutoBlock(Long userId) {
        if (userId == null) return false;
        if (!isAutoBlockEnabled()) return false;

        int threshold = getAutoBlockThreshold();
        if (threshold <= 0) return false;

        int violationCount = getViolationCount(userId);
        if (violationCount >= threshold) {
            try {
                jdbcTemplate.update("UPDATE sys_user SET status = 0 WHERE id = ? AND role = 'USER' AND status = 1", userId);
                log.warn("Auto-blocked user userId={}, violations={} >= threshold={}", userId, violationCount, threshold);
                return true;
            } catch (Exception e) {
                log.error("Failed to auto-block user userId={}", userId, e);
            }
        }
        return false;
    }

    // ==================== Admin Operations ====================

    public Map<String, Object> listAuditLogs(String userId, String contentType, String auditResult,
                                              String keyword, int offset, int limit) {
        StringBuilder where = new StringBuilder("WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (userId != null && !userId.isBlank()) {
            where.append(" AND user_id = ?");
            params.add(Long.parseLong(userId));
        }
        if (contentType != null && !contentType.isBlank()) {
            where.append(" AND content_type = ?");
            params.add(contentType);
        }
        if (auditResult != null && !auditResult.isBlank()) {
            where.append(" AND audit_result = ?");
            params.add(auditResult);
        }
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND (original_content LIKE ? OR violation_detail LIKE ?)");
            params.add("%" + keyword + "%");
            params.add("%" + keyword + "%");
        }

        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM content_audit_log " + where, Long.class, params.toArray());
        if (total == null) total = 0L;

        List<Object> queryParams = new ArrayList<>(params);
        queryParams.add(limit);
        queryParams.add(offset);

        List<Map<String, Object>> items = jdbcTemplate.queryForList(
                "SELECT * FROM content_audit_log " + where + " ORDER BY created_at DESC LIMIT ? OFFSET ?",
                queryParams.toArray());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("items", items);
        result.put("total", total);
        return result;
    }

    public List<Map<String, Object>> listSensitiveWords(String category) {
        if (category != null && !category.isBlank()) {
            return jdbcTemplate.queryForList(
                    "SELECT * FROM sensitive_word WHERE category = ? ORDER BY id DESC", category);
        }
        return jdbcTemplate.queryForList("SELECT * FROM sensitive_word ORDER BY id DESC");
    }

    public void addSensitiveWord(String word, String category) {
        jdbcTemplate.update(
                "INSERT INTO sensitive_word (word, category, enabled) VALUES (?, ?, 1) ON DUPLICATE KEY UPDATE category = VALUES(category), enabled = 1",
                word, category != null ? category : "general");
        refreshWords();
    }

    public void deleteSensitiveWord(Long id) {
        jdbcTemplate.update("DELETE FROM sensitive_word WHERE id = ?", id);
        refreshWords();
    }

    public void deleteAuditLog(Long id) {
        jdbcTemplate.update("DELETE FROM content_audit_log WHERE id = ?", id);
    }

    public int batchDeleteAuditLogs(List<Long> ids) {
        if (ids == null || ids.isEmpty()) return 0;
        String placeholders = String.join(",", ids.stream().map(id -> "?").toList());
        return jdbcTemplate.update("DELETE FROM content_audit_log WHERE id IN (" + placeholders + ")", ids.toArray());
    }

    public void toggleSensitiveWord(Long id, boolean enabled) {
        jdbcTemplate.update("UPDATE sensitive_word SET enabled = ? WHERE id = ?", enabled ? 1 : 0, id);
        refreshWords();
    }

    // ==================== Internal ====================

    private boolean isAuditEnabled() {
        return platformConfigService.getBooleanConfig("contentAudit", "enabled", true);
    }

    private boolean isTextAuditEnabled() {
        return platformConfigService.getBooleanConfig("contentAudit", "textAuditEnabled", true);
    }

    private boolean isImageAuditEnabled() {
        return platformConfigService.getBooleanConfig("contentAudit", "imageAuditEnabled", true);
    }

    private boolean isAiResponseAuditEnabled() {
        return platformConfigService.getBooleanConfig("contentAudit", "aiResponseAuditEnabled", true);
    }

    private boolean isAutoBlockEnabled() {
        return platformConfigService.getBooleanConfig("contentAudit", "autoBlockEnabled", false);
    }

    private int getAutoBlockThreshold() {
        return platformConfigService.getIntConfig("contentAudit", "autoBlockThreshold", 3);
    }

    private void refreshWordsIfNeeded() {
        long now = System.currentTimeMillis();
        if (now - lastRefresh.get() > REFRESH_INTERVAL_MS) {
            refreshWords();
        }
    }

    private synchronized void refreshWords() {
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT word, category FROM sensitive_word WHERE enabled = 1");
            Set<String> words = new HashSet<>();
            Map<String, String> categories = new HashMap<>();
            for (Map<String, Object> row : rows) {
                String w = (String) row.get("word");
                String c = (String) row.get("category");
                if (w != null && !w.isBlank()) {
                    words.add(w.trim());
                    categories.put(w.trim(), c != null ? c : "general");
                }
            }
            this.sensitiveWords = words;
            this.wordCategories = categories;
            lastRefresh.set(System.currentTimeMillis());
        } catch (Exception e) {
            log.warn("Failed to refresh sensitive words: {}", e.getMessage());
        }
    }

    private void saveAuditLog(Long userId, String openid, String contentType, String originalContent,
                               AuditResult result, String mediaPath) {
        try {
            jdbcTemplate.update("""
                    INSERT INTO content_audit_log(user_id, openid, content_type, original_content,
                        audit_result, violation_type, violation_detail, media_path, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, userId, openid, contentType,
                    StringUtils.truncate(originalContent, 2000),
                    result.result(),
                    result.violationType(),
                    StringUtils.truncate(result.detail(), 2000),
                    mediaPath,
                    Timestamp.from(Instant.now()));
        } catch (Exception e) {
            log.error("Failed to save audit log", e);
        }
    }

    private String saveMediaFile(byte[] data, Long userId, String type) {
        try {
            String basePath = platformConfigService.findConfigValue("contentAudit", "mediaStoragePath")
                    .filter(v -> !v.isBlank()).orElse("./audit_media");
            java.io.File dir = new java.io.File(basePath, type);
            if (!dir.exists()) dir.mkdirs();
            String filename = userId + "_" + System.currentTimeMillis() + "." + type;
            java.io.File file = new java.io.File(dir, filename);
            java.nio.file.Files.write(file.toPath(), data);
            return file.getAbsolutePath();
        } catch (Exception e) {
            log.warn("Failed to save audit media: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Calculate skin-tone pixel ratio using HSV color space.
     * Skin tones typically have: H in [0,50], S in [0.23,0.68], V in [0.35,0.95]
     */
    private double calculateSkinRatio(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        // Sample every 4th pixel for performance
        int step = Math.max(1, Math.min(width, height) / 100);
        long total = 0;
        long skinCount = 0;

        for (int y = 0; y < height; y += step) {
            for (int x = 0; x < width; x += step) {
                int rgb = image.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                total++;

                // Convert RGB to HSV
                float[] hsv = java.awt.Color.RGBtoHSB(r, g, b, null);
                float h = hsv[0] * 360;
                float s = hsv[1];
                float v = hsv[2];

                // Skin tone detection in HSV space
                if (h >= 0 && h <= 50 && s >= 0.23f && s <= 0.68f && v >= 0.35f && v <= 0.95f) {
                    skinCount++;
                }
            }
        }
        return total == 0 ? 0 : (double) skinCount / total;
    }

    public record AuditResult(String result, String violationType, String detail) {
        public static AuditResult pass() {
            return new AuditResult("pass", null, null);
        }
        public static AuditResult warn(String type, String detail) {
            return new AuditResult("warn", type, detail);
        }
        public static AuditResult block(String type, String detail) {
            return new AuditResult("block", type, detail);
        }
        public boolean isPass() { return "pass".equals(result); }
        public boolean isWarn() { return "warn".equals(result); }
        public boolean isBlock() { return "block".equals(result); }
        public boolean isViolation() { return !isPass(); }
    }
}
