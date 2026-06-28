package com.yunxi.one.admin.platform;

import com.yunxi.one.common.api.BusinessException;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;

import static com.yunxi.one.common.util.DateTimeUtils.toOffsetDateTime;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.net.URI;
import java.util.Base64;
import java.util.Locale;
import java.util.Set;

@Service
public class AdminPlatformConfigService {
    private static final int MAX_IMAGE_BYTES = 2 * 1024 * 1024;
    private static final Set<String> IMAGE_CONFIG_KEYS = Set.of(
            "customerServiceQrcode", "homeCardAvatarUrl", "wechatIconUrl", "alipayIconUrl");
    private final JdbcTemplate jdbcTemplate;
    private final RowMapper<PlatformConfigView> configRowMapper = (rs, rowNum) ->
            new PlatformConfigView(rs.getString("config_key"), rs.getString("config_value"));
    private final RowMapper<AnnouncementView> announcementRowMapper = (rs, rowNum) -> new AnnouncementView(
            rs.getLong("id"), rs.getString("title"), rs.getString("content"), rs.getBoolean("enabled"),
            toOffsetDateTime(rs.getTimestamp("created_at")), toOffsetDateTime(rs.getTimestamp("updated_at")));

    public AdminPlatformConfigService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<PlatformConfigView> listConfigs(String groupKey) {
        try {
            return redactSecrets(jdbcTemplate.query("""
                    SELECT config_key, config_value FROM platform_config
                    WHERE group_key = ?
                    ORDER BY config_key ASC
                    """, configRowMapper, groupKey));
        } catch (DataAccessException exception) {
            throw new BusinessException(40074, "平台配置表未初始化，请先执行数据库迁移");
        }
    }

    public List<PlatformConfigView> saveConfigs(String groupKey, List<SaveConfigRequest> requests) {
        for (SaveConfigRequest request : requests) {
            saveConfig(groupKey, request.getConfigKey(), request.getConfigValue());
        }
        return listConfigs(groupKey);
    }

    public void setConfig(String groupKey, String configKey, String configValue) {
        saveConfig(groupKey, configKey, configValue);
    }

    public Optional<String> findConfigValue(String groupKey, String configKey) {
        try {
            return jdbcTemplate.query("""
                            SELECT config_value FROM platform_config
                            WHERE group_key = ? AND config_key = ?
                            LIMIT 1
                            """, (rs, rowNum) -> rs.getString("config_value"), groupKey, configKey)
                    .stream()
                    .findFirst();
        } catch (DataAccessException exception) {
            return Optional.empty();
        }
    }

    public int getIntConfig(String groupKey, String configKey, int defaultValue) {
        return findConfigValue(groupKey, configKey)
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .map(value -> {
                    try {
                        return Integer.parseInt(value);
                    } catch (NumberFormatException exception) {
                        return defaultValue;
                    }
                })
                .orElse(defaultValue);
    }

    public boolean getBooleanConfig(String groupKey, String configKey, boolean defaultValue) {
        return findConfigValue(groupKey, configKey)
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .map(value -> "true".equalsIgnoreCase(value) || "1".equals(value) || "yes".equalsIgnoreCase(value))
                .orElse(defaultValue);
    }

    public List<AnnouncementView> listAnnouncements() {
        return jdbcTemplate.query("SELECT * FROM platform_announcement ORDER BY id DESC", announcementRowMapper);
    }

    public AnnouncementView createAnnouncement(SaveAnnouncementRequest request) {
        OffsetDateTime now = OffsetDateTime.now();
        jdbcTemplate.update("""
                INSERT INTO platform_announcement(title, content, enabled, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?)
                """, request.getTitle(), request.getContent(), request.getEnabled() == null || request.getEnabled(),
                Timestamp.from(now.toInstant()), Timestamp.from(now.toInstant()));
        return listAnnouncements().get(0);
    }

    public AnnouncementView updateAnnouncement(Long id, SaveAnnouncementRequest request) {
        OffsetDateTime now = OffsetDateTime.now();
        jdbcTemplate.update("""
                UPDATE platform_announcement
                SET title = ?, content = ?, enabled = ?, updated_at = ?
                WHERE id = ?
                """, request.getTitle(), request.getContent(), request.getEnabled() == null || request.getEnabled(),
                Timestamp.from(now.toInstant()), id);
        return listAnnouncements().stream().filter(item -> item.getId().equals(id)).findFirst().orElse(null);
    }

    public AnnouncementView updateAnnouncementEnabled(Long id, Boolean enabled) {
        boolean targetEnabled = Boolean.TRUE.equals(enabled);
        OffsetDateTime now = OffsetDateTime.now();
        if (targetEnabled) {
            jdbcTemplate.update("UPDATE platform_announcement SET enabled = 0, updated_at = ? WHERE id <> ?",
                    Timestamp.from(now.toInstant()), id);
        }
        jdbcTemplate.update("""
                UPDATE platform_announcement
                SET enabled = ?, updated_at = ?
                WHERE id = ?
                """, targetEnabled, Timestamp.from(now.toInstant()), id);
        return listAnnouncements().stream()
                .filter(item -> item.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new BusinessException(40482, "公告不存在"));
    }

    public List<AnnouncementView> listEnabledAnnouncements() {
        return jdbcTemplate.query("""
                SELECT * FROM platform_announcement
                WHERE enabled = 1
                ORDER BY updated_at DESC, id DESC
                """, announcementRowMapper);
    }

    public AnnouncementView getActiveAnnouncement() {
        return listEnabledAnnouncements().stream().findFirst().orElse(null);
    }

    public void deleteAnnouncement(Long id) {
        jdbcTemplate.update("DELETE FROM platform_announcement WHERE id = ?", id);
    }

    private void saveConfig(String groupKey, String key, String value) {
        if (isSecretKey(key) && (value == null || value.isBlank())
                && findConfigValue(groupKey, key).isPresent()) {
            return;
        }
        if (IMAGE_CONFIG_KEYS.contains(key) && value != null && !value.isBlank()) {
            validateImageValue(value);
        }
        try {
            jdbcTemplate.update("""
                    INSERT INTO platform_config(group_key, config_key, config_value, updated_at)
                    VALUES (?, ?, ?, ?)
                    ON DUPLICATE KEY UPDATE config_value = VALUES(config_value), updated_at = VALUES(updated_at)
                    """, groupKey, key, value, Timestamp.from(OffsetDateTime.now().toInstant()));
        } catch (DataAccessException exception) {
            throw new BusinessException(40074, "平台配置表未初始化，请先执行数据库迁移");
        }
    }

    private static boolean isSecretKey(String key) {
        String normalized = key == null ? "" : key.toLowerCase(Locale.ROOT);
        boolean credentialPassword = normalized.contains("password") && !normalized.contains("template");
        return credentialPassword || normalized.contains("secret")
                || normalized.contains("privatekey") || normalized.contains("apikey")
                || normalized.contains("apiv3key");
    }

    private static List<PlatformConfigView> redactSecrets(List<PlatformConfigView> configs) {
        return configs.stream().map(config -> isSecretKey(config.getConfigKey())
                ? new PlatformConfigView(config.getConfigKey(), "", config.isConfigured())
                : config).toList();
    }

    private static void validateImageValue(String value) {
        if (value.startsWith("data:")) {
            validateDataImage(value);
            return;
        }
        try {
            URI uri = URI.create(value);
            if (!("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
                    || uri.getHost() == null || value.length() > 2048) {
                throw new IllegalArgumentException();
            }
        } catch (IllegalArgumentException exception) {
            throw new BusinessException(40075, "图片地址仅支持 HTTP(S) URL 或受支持的图片 Data URL");
        }
    }

    private static void validateDataImage(String value) {
        int comma = value.indexOf(',');
        if (comma < 0 || !value.substring(0, comma).matches(
                "data:image/(png|jpeg|webp|gif);base64")) {
            throw new BusinessException(40075, "仅支持 PNG、JPEG、WebP 或 GIF 图片");
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(value.substring(comma + 1));
        } catch (IllegalArgumentException exception) {
            throw new BusinessException(40075, "图片 Base64 数据无效");
        }
        if (bytes.length == 0 || bytes.length > MAX_IMAGE_BYTES || !hasSupportedImageSignature(bytes)) {
            throw new BusinessException(40075, "图片格式无效或大小超过 2MB");
        }
    }

    private static boolean hasSupportedImageSignature(byte[] bytes) {
        boolean png = bytes.length >= 8 && (bytes[0] & 0xff) == 0x89 && bytes[1] == 0x50
                && bytes[2] == 0x4e && bytes[3] == 0x47;
        boolean jpeg = bytes.length >= 3 && (bytes[0] & 0xff) == 0xff && (bytes[1] & 0xff) == 0xd8
                && (bytes[2] & 0xff) == 0xff;
        boolean gif = bytes.length >= 6 && bytes[0] == 'G' && bytes[1] == 'I' && bytes[2] == 'F';
        boolean webp = bytes.length >= 12 && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F'
                && bytes[3] == 'F' && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P';
        return png || jpeg || gif || webp;
    }

}
