package com.yunxi.one.admin.sticker;

import com.yunxi.one.common.api.BusinessException;
import com.yunxi.one.common.util.DateTimeUtils;
import com.yunxi.one.common.security.UploadedImageValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.List;

@Service
public class AdminStickerService {

    private static final Logger log = LoggerFactory.getLogger(AdminStickerService.class);
    private static final long MAX_FILE_SIZE = 2 * 1024 * 1024; // 2MB

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<StickerView> viewRowMapper = (rs, rowNum) -> {
        byte[] imageData = rs.getBytes("image_data");
        long packIdRaw = rs.getLong("pack_id");
        Long packId = rs.wasNull() ? null : packIdRaw;
        return new StickerView(
                rs.getLong("id"),
                rs.getString("name"),
                rs.getString("display_name"),
                packId,
                imageData != null && imageData.length > 0,
                rs.getString("content_type"),
                rs.getLong("file_size"),
                rs.getInt("enabled") == 1,
                rs.getInt("sort_order"),
                DateTimeUtils.toOffsetDateTime(rs.getTimestamp("created_at")),
                DateTimeUtils.toOffsetDateTime(rs.getTimestamp("updated_at"))
        );
    };

    public AdminStickerService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<StickerView> listAll() {
        return jdbcTemplate.query(
                "SELECT id, name, display_name, pack_id, image_data, content_type, file_size, enabled, sort_order, created_at, updated_at " +
                "FROM sticker ORDER BY sort_order ASC, id ASC", viewRowMapper);
    }

    public List<StickerView> listByPack(Long packId) {
        return jdbcTemplate.query(
                "SELECT id, name, display_name, pack_id, image_data, content_type, file_size, enabled, sort_order, created_at, updated_at " +
                "FROM sticker WHERE pack_id = ? ORDER BY sort_order ASC, id ASC", viewRowMapper, packId);
    }

    public StickerView findById(Long id) {
        List<StickerView> list = jdbcTemplate.query(
                "SELECT id, name, display_name, pack_id, image_data, content_type, file_size, enabled, sort_order, created_at, updated_at " +
                "FROM sticker WHERE id = ?", viewRowMapper, id);
        return list.stream().findFirst()
                .orElseThrow(() -> new BusinessException(40480, "表情包未找到"));
    }

    public StickerView create(SaveStickerRequest request) {
        String name = request.getName().trim().toLowerCase();
        checkNameUnique(name, null);

        KeyHolder keyHolder = new GeneratedKeyHolder();
        OffsetDateTime now = OffsetDateTime.now();
        Long packId = request.getPackId();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO sticker(name, display_name, pack_id, image_data, content_type, file_size, enabled, sort_order, created_at, updated_at) " +
                    "VALUES (?, ?, ?, X'', 'image/png', 0, 1, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, name);
            ps.setString(2, request.getDisplayName().trim());
            if (packId != null) { ps.setLong(3, packId); } else { ps.setNull(3, java.sql.Types.BIGINT); }
            ps.setInt(4, request.getSortOrder() != null ? request.getSortOrder() : 0);
            ps.setTimestamp(5, Timestamp.from(now.toInstant()));
            ps.setTimestamp(6, Timestamp.from(now.toInstant()));
            return ps;
        }, keyHolder);
        return findById(keyHolder.getKey().longValue());
    }

    public StickerView update(Long id, SaveStickerRequest request) {
        findById(id);
        String name = request.getName().trim().toLowerCase();
        checkNameUnique(name, id);

        OffsetDateTime now = OffsetDateTime.now();
        Long packId = request.getPackId();
        jdbcTemplate.update(
                "UPDATE sticker SET name = ?, display_name = ?, pack_id = ?, sort_order = ?, updated_at = ? WHERE id = ?",
                name, request.getDisplayName().trim(),
                packId,
                request.getSortOrder() != null ? request.getSortOrder() : 0,
                Timestamp.from(now.toInstant()), id);
        return findById(id);
    }

    public StickerView uploadImage(Long id, MultipartFile file) {
        findById(id);
        if (file == null || file.isEmpty()) {
            throw new BusinessException(40481, "请选择要上传的图片");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException(40483, "图片大小不能超过 2MB");
        }
        try {
            byte[] imageData = file.getBytes();
            String contentType = UploadedImageValidator.validate(imageData, file.getContentType(),
                    (int) MAX_FILE_SIZE);
            OffsetDateTime now = OffsetDateTime.now();
            jdbcTemplate.update(
                    "UPDATE sticker SET image_data = ?, content_type = ?, file_size = ?, updated_at = ? WHERE id = ?",
                    imageData, contentType, imageData.length, Timestamp.from(now.toInstant()), id);
            log.info("Uploaded sticker image: id={}, size={}, contentType={}", id, imageData.length, contentType);
            return findById(id);
        } catch (IOException e) {
            throw new BusinessException(40484, "读取图片文件失败: " + e.getMessage());
        }
    }

    public void updateEnabled(Long id, Boolean enabled) {
        findById(id);
        OffsetDateTime now = OffsetDateTime.now();
        jdbcTemplate.update("UPDATE sticker SET enabled = ?, updated_at = ? WHERE id = ?",
                Boolean.TRUE.equals(enabled) ? 1 : 0, Timestamp.from(now.toInstant()), id);
    }

    public void delete(Long id) {
        int updated = jdbcTemplate.update("DELETE FROM sticker WHERE id = ?", id);
        if (updated == 0) {
            throw new BusinessException(40480, "表情包未找到");
        }
    }

    private void checkNameUnique(String name, Long excludeId) {
        String sql = excludeId != null
                ? "SELECT COUNT(*) FROM sticker WHERE name = ? AND id != ?"
                : "SELECT COUNT(*) FROM sticker WHERE name = ?";
        Object[] args = excludeId != null ? new Object[]{name, excludeId} : new Object[]{name};
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, args);
        if (count != null && count > 0) {
            throw new BusinessException(40485, "表情包名称标识「" + name + "」已存在");
        }
    }

    public StickerImageData getImageData(Long id) {
        List<StickerImageData> list = jdbcTemplate.query(
                "SELECT image_data, content_type FROM sticker WHERE id = ?",
                (rs, rowNum) -> new StickerImageData(rs.getBytes("image_data"), rs.getString("content_type")),
                id);
        return list.stream().findFirst().orElse(null);
    }

    /**
     * Get image data for a sticker by name or display_name. Used by StickerService for sending.
     */
    public StickerImageData getImageDataByName(String name) {
        // Try by name first
        List<StickerImageData> list = jdbcTemplate.query(
                "SELECT image_data, content_type FROM sticker WHERE name = ? AND enabled = 1",
                (rs, rowNum) -> new StickerImageData(rs.getBytes("image_data"), rs.getString("content_type")),
                name.toLowerCase());
        if (!list.isEmpty()) {
            return list.get(0);
        }
        // Fallback: try by display_name
        list = jdbcTemplate.query(
                "SELECT image_data, content_type FROM sticker WHERE display_name = ? AND enabled = 1",
                (rs, rowNum) -> new StickerImageData(rs.getBytes("image_data"), rs.getString("content_type")),
                name);
        return list.stream().findFirst().orElse(null);
    }

    /**
     * Get image data for a sticker by ID. Used for public image serving.
     */
    public StickerImageData getImageDataById(Long id) {
        List<StickerImageData> list = jdbcTemplate.query(
                "SELECT s.image_data, s.content_type FROM sticker s " +
                        "JOIN sticker_pack p ON p.id = s.pack_id " +
                        "WHERE s.id = ? AND s.enabled = 1 AND p.enabled = 1 " +
                        "AND p.user_visible = 1 AND p.user_id IS NULL",
                (rs, rowNum) -> new StickerImageData(rs.getBytes("image_data"), rs.getString("content_type")),
                id);
        return list.stream().findFirst().orElse(null);
    }

    /**
     * Get all enabled sticker names that have image data, for prompt instructions.
     */
    public java.util.Map<String, String> getEnabledStickerNames() {
        return jdbcTemplate.query(
                "SELECT name, display_name FROM sticker WHERE enabled = 1 AND image_data IS NOT NULL AND LENGTH(image_data) > 0 ORDER BY sort_order ASC",
                (rs, rowNum) -> new String[]{rs.getString("name"), rs.getString("display_name")}
        ).stream().collect(java.util.stream.Collectors.toMap(arr -> arr[0], arr -> arr[1], (a, b) -> a));
    }

    public record StickerImageData(byte[] imageData, String contentType) {}
}
