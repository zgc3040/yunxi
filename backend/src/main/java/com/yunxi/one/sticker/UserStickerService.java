package com.yunxi.one.sticker;

import com.yunxi.one.admin.sticker.AdminStickerService;
import com.yunxi.one.admin.sticker.StickerPackView;
import com.yunxi.one.common.api.BusinessException;
import com.yunxi.one.common.security.BoundedUploadReader;
import com.yunxi.one.common.security.UploadedImageValidator;
import com.yunxi.one.common.util.DateTimeUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class UserStickerService {

    private static final Logger log = LoggerFactory.getLogger(UserStickerService.class);
    private static final int MAX_STICKER_SIZE = 5 * 1024 * 1024;

    private final JdbcTemplate jdbcTemplate;
    private final AdminStickerService adminStickerService;

    private final RowMapper<StickerPackView> packRowMapper = (rs, rowNum) -> {
        byte[] coverData = rs.getBytes("cover_image_data");
        return new StickerPackView(
                rs.getLong("id"),
                rs.getString("name"),
                rs.getString("description"),
                coverData != null && coverData.length > 0,
                rs.getString("cover_content_type"),
                rs.getInt("enabled") == 1,
                rs.getInt("user_visible") == 1,
                rs.getInt("sort_order"),
                0,
                DateTimeUtils.toOffsetDateTime(rs.getTimestamp("created_at")),
                DateTimeUtils.toOffsetDateTime(rs.getTimestamp("updated_at"))
        );
    };

    public UserStickerService(JdbcTemplate jdbcTemplate, AdminStickerService adminStickerService) {
        this.jdbcTemplate = jdbcTemplate;
        this.adminStickerService = adminStickerService;
    }

    public List<StickerPackView> listUserPacks(Long userId) {
        List<StickerPackView> packs = jdbcTemplate.query(
                "SELECT id, name, description, cover_image_data, cover_content_type, enabled, user_visible, sort_order, created_at, updated_at " +
                "FROM sticker_pack WHERE user_id = ? ORDER BY created_at DESC", packRowMapper, userId);
        packs.forEach(p -> {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM sticker WHERE pack_id = ?", Integer.class, p.getId());
            p.setStickerCount(count == null ? 0 : count);
        });
        return packs;
    }

    /**
     * Get or create the user's single default pack. Auto-creates "我的表情包" if none exists.
     */
    public StickerPackView getOrCreateDefaultPack(Long userId) {
        List<StickerPackView> packs = listUserPacks(userId);
        if (!packs.isEmpty()) {
            return packs.get(0);
        }
        StickerPackView pack = createPack(userId, "我的表情包", "");
        // Auto-activate this pack
        jdbcTemplate.update("UPDATE sys_user SET active_sticker_pack_id = ? WHERE id = ?", pack.getId(), userId);
        return pack;
    }

    public StickerPackView createPack(Long userId, String name, String description) {
        OffsetDateTime now = OffsetDateTime.now();
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO sticker_pack(name, description, user_id, enabled, user_visible, sort_order, created_at, updated_at) " +
                    "VALUES (?, ?, ?, 1, 0, 0, ?, ?)", Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, name.trim());
            ps.setString(2, description != null ? description.trim() : "");
            ps.setLong(3, userId);
            ps.setTimestamp(4, Timestamp.from(now.toInstant()));
            ps.setTimestamp(5, Timestamp.from(now.toInstant()));
            return ps;
        }, keyHolder);
        long packId = keyHolder.getKey().longValue();
        return findUserPack(userId, packId);
    }

    public StickerPackView findUserPack(Long userId, Long packId) {
        List<StickerPackView> list = jdbcTemplate.query(
                "SELECT id, name, description, cover_image_data, cover_content_type, enabled, user_visible, sort_order, created_at, updated_at " +
                "FROM sticker_pack WHERE id = ? AND user_id = ?", packRowMapper, packId, userId);
        StickerPackView view = list.stream().findFirst()
                .orElseThrow(() -> new BusinessException(40490, "表情包集合未找到"));
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sticker WHERE pack_id = ?", Integer.class, packId);
        view.setStickerCount(count == null ? 0 : count);
        return view;
    }

    public void deletePack(Long userId, Long packId) {
        StickerPackView pack = findUserPack(userId, packId);
        // Unlink stickers
        jdbcTemplate.update("UPDATE sticker SET pack_id = NULL WHERE pack_id = ?", packId);
        // Delete stickers that were only in this pack
        jdbcTemplate.update("DELETE FROM sticker WHERE pack_id = ? AND name LIKE 'user_%'", packId);
        jdbcTemplate.update("DELETE FROM sticker_pack WHERE id = ? AND user_id = ?", packId, userId);
        // Clear active pack if it was this one
        jdbcTemplate.update("UPDATE sys_user SET active_sticker_pack_id = NULL WHERE id = ? AND active_sticker_pack_id = ?",
                userId, packId);
    }

    public Map<String, Object> uploadSticker(Long userId, Long packId, MultipartFile file, String displayName) {
        findUserPack(userId, packId);
        if (file == null || file.isEmpty()) {
            throw new BusinessException(40495, "请选择要上传的图片");
        }
        if (file.getSize() > MAX_STICKER_SIZE) {
            throw new BusinessException(40497, "图片大小不能超过 5MB");
        }
        byte[] imageData;
        try (InputStream input = file.getInputStream()) {
            imageData = BoundedUploadReader.read(input, MAX_STICKER_SIZE, 40497, "图片大小不能超过 5MB");
        } catch (IOException e) {
            throw new BusinessException(40498, "读取图片失败");
        }
        String contentType = UploadedImageValidator.validate(imageData, file.getContentType(), MAX_STICKER_SIZE);

        // ponytail: 用用户填的名称同时作为 name 和 display_name，AI 引用时能匹配到
        String finalDisplayName = (displayName != null && !displayName.isBlank()) ? displayName.trim()
                : (file.getOriginalFilename() != null ? file.getOriginalFilename() : "表情");

        // ponytail: 同一个表情包内不允许重名，避免 AI 引用时匹配到错误图片
        Integer dupCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sticker WHERE pack_id = ? AND display_name = ?", Integer.class, packId, finalDisplayName);
        if (dupCount != null && dupCount > 0) {
            throw new BusinessException(40496, "表情包中已存在名称「" + finalDisplayName + "」，请换一个名称");
        }

        String stickerName = finalDisplayName;
        OffsetDateTime now = OffsetDateTime.now();
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO sticker(name, display_name, pack_id, image_data, content_type, file_size, enabled, sort_order, created_at, updated_at) " +
                    "VALUES (?, ?, ?, ?, ?, ?, 1, 0, ?, ?)", Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, stickerName);
            ps.setString(2, finalDisplayName);
            ps.setLong(3, packId);
            ps.setBytes(4, imageData);
            ps.setString(5, contentType);
            ps.setLong(6, imageData.length);
            ps.setTimestamp(7, Timestamp.from(now.toInstant()));
            ps.setTimestamp(8, Timestamp.from(now.toInstant()));
            return ps;
        }, keyHolder);

        // Set first image as pack cover if no cover exists
        Boolean hasCover = jdbcTemplate.queryForObject(
                "SELECT cover_image_data IS NOT NULL AND LENGTH(cover_image_data) > 0 FROM sticker_pack WHERE id = ?",
                Boolean.class, packId);
        if (hasCover != null && !hasCover) {
            jdbcTemplate.update("UPDATE sticker_pack SET cover_image_data = ?, cover_content_type = ? WHERE id = ?",
                    imageData, contentType, packId);
        }

        log.info("User uploaded sticker: userId={}, packId={}, stickerName={}, size={}", userId, packId, stickerName, imageData.length);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", keyHolder.getKey().longValue());
        result.put("name", stickerName);
        result.put("displayName", finalDisplayName);
        return result;
    }

    public List<Map<String, Object>> listStickers(Long userId, Long packId) {
        findUserPack(userId, packId);
        return jdbcTemplate.query(
                "SELECT id, name, display_name, content_type, file_size FROM sticker WHERE pack_id = ? AND enabled = 1 ORDER BY sort_order ASC, id ASC",
                (rs, rowNum) -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", rs.getLong("id"));
                    m.put("name", rs.getString("name"));
                    m.put("displayName", rs.getString("display_name"));
                    m.put("contentType", rs.getString("content_type"));
                    m.put("fileSize", rs.getLong("file_size"));
                    return m;
                }, packId);
    }

    public AdminStickerService.StickerImageData getStickerImage(Long userId, Long stickerId) {
        List<AdminStickerService.StickerImageData> list = jdbcTemplate.query(
                "SELECT s.image_data, s.content_type FROM sticker s " +
                        "JOIN sticker_pack p ON p.id = s.pack_id " +
                        "WHERE s.id = ? AND p.user_id = ? AND s.enabled = 1",
                (rs, rowNum) -> new AdminStickerService.StickerImageData(
                        rs.getBytes("image_data"), rs.getString("content_type")),
                stickerId, userId);
        return list.stream().findFirst().orElse(null);
    }

    public void renameSticker(Long userId, Long stickerId, String displayName) {
        Long packId = jdbcTemplate.queryForObject(
                "SELECT s.pack_id FROM sticker s JOIN sticker_pack p ON s.pack_id = p.id WHERE s.id = ? AND p.user_id = ?",
                Long.class, stickerId, userId);
        if (packId == null) {
            throw new BusinessException(40499, "表情包未找到");
        }
        Integer dupCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sticker WHERE pack_id = ? AND display_name = ? AND id != ?",
                Integer.class, packId, displayName, stickerId);
        if (dupCount != null && dupCount > 0) {
            throw new BusinessException(40496, "表情包中已存在名称「" + displayName + "」，请换一个名称");
        }
        jdbcTemplate.update("UPDATE sticker SET name = ?, display_name = ?, updated_at = ? WHERE id = ?",
                displayName, displayName, Timestamp.from(OffsetDateTime.now().toInstant()), stickerId);
    }

    public void deleteSticker(Long userId, Long stickerId) {
        // Get the pack_id before deletion
        Long packId = jdbcTemplate.queryForObject(
                "SELECT s.pack_id FROM sticker s JOIN sticker_pack p ON s.pack_id = p.id WHERE s.id = ? AND p.user_id = ?",
                Long.class, stickerId, userId);
        if (packId == null) {
            throw new BusinessException(40499, "表情包未找到");
        }

        jdbcTemplate.update("DELETE FROM sticker WHERE id = ?", stickerId);

        // If no stickers left, clear the cover image
        Integer remaining = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sticker WHERE pack_id = ?", Integer.class, packId);
        if (remaining == null || remaining == 0) {
            jdbcTemplate.update(
                    "UPDATE sticker_pack SET cover_image_data = NULL, cover_content_type = NULL, updated_at = ? WHERE id = ?",
                    Timestamp.from(OffsetDateTime.now().toInstant()), packId);
        }
    }

    public void setActivePack(Long userId, Long packId) {
        if (packId != null) {
            // Verify pack exists (system or user)
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM sticker_pack WHERE id = ?", Integer.class, packId);
            if (count == null || count == 0) {
                throw new BusinessException(40490, "表情包集合未找到");
            }
        }
        jdbcTemplate.update("UPDATE sys_user SET active_sticker_pack_id = ? WHERE id = ?", packId, userId);
    }

    public Long getActivePackId(Long userId) {
        List<Long> list = jdbcTemplate.queryForList(
                "SELECT active_sticker_pack_id FROM sys_user WHERE id = ?", Long.class, userId);
        return list.isEmpty() ? null : list.get(0);
    }

    /**
     * Get sticker names from user's active pack for AI prompt.
     * Returns null if no active pack is set.
     */
    public Map<String, String> getActivePackStickerNames(Long userId) {
        Long activePackId = getActivePackId(userId);
        if (activePackId == null) {
            return null;
        }
        // Verify the pack still exists
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sticker_pack WHERE id = ?", Integer.class, activePackId);
        if (count == null || count == 0) {
            return null;
        }
        return jdbcTemplate.query(
                "SELECT name, display_name FROM sticker WHERE pack_id = ? AND enabled = 1 AND image_data IS NOT NULL AND LENGTH(image_data) > 0 ORDER BY sort_order ASC",
                rs -> {
                    Map<String, String> map = new LinkedHashMap<>();
                    while (rs.next()) {
                        map.put(rs.getString("name"), rs.getString("display_name"));
                    }
                    return map;
                }, activePackId);
    }

    /**
     * Get sticker image data by name, restricted to a specific pack.
     */
    public AdminStickerService.StickerImageData getStickerImageByNameInPack(Long packId, String stickerName) {
        // ponytail: 同时匹配 name 和 display_name，兼容旧数据
        List<AdminStickerService.StickerImageData> list = jdbcTemplate.query(
                "SELECT image_data, content_type FROM sticker WHERE (name = ? OR display_name = ?) AND pack_id = ? AND enabled = 1",
                (rs, rowNum) -> new AdminStickerService.StickerImageData(rs.getBytes("image_data"), rs.getString("content_type")),
                stickerName, stickerName, packId);
        return list.stream().findFirst().orElse(null);
    }
}
