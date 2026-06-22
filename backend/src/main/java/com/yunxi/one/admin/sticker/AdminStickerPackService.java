package com.yunxi.one.admin.sticker;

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

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

@Service
public class AdminStickerPackService {

    private static final Logger log = LoggerFactory.getLogger(AdminStickerPackService.class);
    private static final long MAX_COVER_SIZE = 2 * 1024 * 1024;
    private static final int MAX_STICKER_SIZE = 10 * 1024 * 1024;
    private static final int MAX_ZIP_ENTRIES = 500;
    private static final long MAX_ZIP_UNCOMPRESSED_SIZE = 50L * 1024 * 1024;

    private final JdbcTemplate jdbcTemplate;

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

    public AdminStickerPackService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<StickerPackView> listAll() {
        List<StickerPackView> packs = jdbcTemplate.query(
                "SELECT id, name, description, cover_image_data, cover_content_type, enabled, user_visible, sort_order, created_at, updated_at " +
                "FROM sticker_pack WHERE user_id IS NULL ORDER BY sort_order ASC, id ASC", packRowMapper);
        packs.forEach(this::fillStickerCount);
        return packs;
    }

    public StickerPackView findById(Long id) {
        List<StickerPackView> list = jdbcTemplate.query(
                "SELECT id, name, description, cover_image_data, cover_content_type, enabled, user_visible, sort_order, created_at, updated_at " +
                "FROM sticker_pack WHERE id = ?", packRowMapper, id);
        StickerPackView view = list.stream().findFirst()
                .orElseThrow(() -> new BusinessException(40490, "表情包集合未找到"));
        fillStickerCount(view);
        return view;
    }

    private void fillStickerCount(StickerPackView view) {
        try {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM sticker WHERE pack_id = ?", Integer.class, view.getId());
            view.setStickerCount(count == null ? 0 : count);
        } catch (Exception ignored) {
        }
    }

    public StickerPackView create(SaveStickerPackRequest request) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        OffsetDateTime now = OffsetDateTime.now();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO sticker_pack(name, description, enabled, sort_order, created_at, updated_at) " +
                    "VALUES (?, ?, 1, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, request.getName().trim());
            ps.setString(2, request.getDescription() != null ? request.getDescription().trim() : "");
            ps.setInt(3, request.getSortOrder() != null ? request.getSortOrder() : 0);
            ps.setTimestamp(4, Timestamp.from(now.toInstant()));
            ps.setTimestamp(5, Timestamp.from(now.toInstant()));
            return ps;
        }, keyHolder);
        return findById(keyHolder.getKey().longValue());
    }

    public StickerPackView update(Long id, SaveStickerPackRequest request) {
        findById(id);
        OffsetDateTime now = OffsetDateTime.now();
        jdbcTemplate.update(
                "UPDATE sticker_pack SET name = ?, description = ?, sort_order = ?, updated_at = ? WHERE id = ?",
                request.getName().trim(),
                request.getDescription() != null ? request.getDescription().trim() : "",
                request.getSortOrder() != null ? request.getSortOrder() : 0,
                Timestamp.from(now.toInstant()), id);
        return findById(id);
    }

    public StickerPackView uploadCover(Long id, MultipartFile file) {
        findById(id);
        if (file == null || file.isEmpty()) {
            throw new BusinessException(40491, "请选择要上传的封面图片");
        }
        if (file.getSize() > MAX_COVER_SIZE) {
            throw new BusinessException(40493, "封面图片大小不能超过 2MB");
        }
        try {
            byte[] imageData = file.getBytes();
            String contentType = UploadedImageValidator.validate(
                    imageData, file.getContentType(), (int) MAX_COVER_SIZE);
            OffsetDateTime now = OffsetDateTime.now();
            jdbcTemplate.update(
                    "UPDATE sticker_pack SET cover_image_data = ?, cover_content_type = ?, updated_at = ? WHERE id = ?",
                    imageData, contentType, Timestamp.from(now.toInstant()), id);
            log.info("Uploaded sticker pack cover: id={}, size={}", id, imageData.length);
            return findById(id);
        } catch (IOException e) {
            throw new BusinessException(40494, "读取封面图片失败: " + e.getMessage());
        }
    }

    public void updateEnabled(Long id, Boolean enabled) {
        findById(id);
        OffsetDateTime now = OffsetDateTime.now();
        jdbcTemplate.update("UPDATE sticker_pack SET enabled = ?, updated_at = ? WHERE id = ?",
                Boolean.TRUE.equals(enabled) ? 1 : 0, Timestamp.from(now.toInstant()), id);
    }

    public void updateUserVisible(Long id, Boolean userVisible) {
        findById(id);
        OffsetDateTime now = OffsetDateTime.now();
        jdbcTemplate.update("UPDATE sticker_pack SET user_visible = ?, updated_at = ? WHERE id = ?",
                Boolean.TRUE.equals(userVisible) ? 1 : 0, Timestamp.from(now.toInstant()), id);
    }

    public void delete(Long id) {
        // Unlink stickers from this pack first
        jdbcTemplate.update("UPDATE sticker SET pack_id = NULL WHERE pack_id = ?", id);
        int updated = jdbcTemplate.update("DELETE FROM sticker_pack WHERE id = ?", id);
        if (updated == 0) {
            throw new BusinessException(40490, "表情包集合未找到");
        }
    }

    public byte[] getCoverData(Long id) {
        List<byte[]> list = jdbcTemplate.query(
                "SELECT cover_image_data FROM sticker_pack WHERE id = ?",
                (rs, rowNum) -> rs.getBytes("cover_image_data"), id);
        return list.stream().findFirst().orElse(null);
    }

    public byte[] getPublicCoverData(Long id) {
        List<byte[]> list = jdbcTemplate.query(
                "SELECT cover_image_data FROM sticker_pack " +
                        "WHERE id = ? AND enabled = 1 AND user_visible = 1 AND user_id IS NULL",
                (rs, rowNum) -> rs.getBytes("cover_image_data"), id);
        return list.stream().findFirst().orElse(null);
    }

    /**
     * List packs visible to users: enabled + user_visible + has stickers with images.
     */
    public List<StickerPackView> listVisibleForUser() {
        List<StickerPackView> packs = jdbcTemplate.query(
                "SELECT id, name, description, cover_image_data, cover_content_type, enabled, user_visible, sort_order, created_at, updated_at " +
                "FROM sticker_pack WHERE enabled = 1 AND user_visible = 1 AND user_id IS NULL " +
                        "ORDER BY sort_order ASC, id ASC", packRowMapper);
        packs.forEach(this::fillStickerCount);
        return packs;
    }

    /**
     * Get visible stickers in a pack (for user browsing).
     */
    public List<Map<String, Object>> getVisibleStickersInPack(Long packId) {
        return jdbcTemplate.query(
                "SELECT s.id, s.name, s.display_name, s.content_type, s.file_size, s.image_data " +
                        "FROM sticker s JOIN sticker_pack p ON p.id = s.pack_id " +
                        "WHERE s.pack_id = ? AND s.enabled = 1 AND p.enabled = 1 AND p.user_visible = 1 " +
                        "AND p.user_id IS NULL " +
                        "AND s.image_data IS NOT NULL AND LENGTH(s.image_data) > 0 " +
                        "ORDER BY s.sort_order ASC, s.id ASC",
                (rs, rowNum) -> {
                    Map<String, Object> m = new java.util.LinkedHashMap<>();
                    m.put("id", rs.getLong("id"));
                    m.put("name", rs.getString("name"));
                    m.put("displayName", rs.getString("display_name"));
                    m.put("contentType", rs.getString("content_type"));
                    m.put("fileSize", rs.getLong("file_size"));
                    return m;
                }, packId);
    }

    public String getCoverContentType(Long id) {
        List<String> list = jdbcTemplate.query(
                "SELECT cover_content_type FROM sticker_pack WHERE id = ?",
                (rs, rowNum) -> rs.getString("cover_content_type"), id);
        return list.stream().findFirst().orElse("image/png");
    }

    public String getPublicCoverContentType(Long id) {
        List<String> list = jdbcTemplate.query(
                "SELECT cover_content_type FROM sticker_pack " +
                        "WHERE id = ? AND enabled = 1 AND user_visible = 1 AND user_id IS NULL",
                (rs, rowNum) -> rs.getString("cover_content_type"), id);
        return list.stream().findFirst().orElse("image/png");
    }

    /**
     * Import a zip file: create a new pack and add all images inside as stickers.
     */
    @Transactional
    public Map<String, Object> importZip(MultipartFile file, String packName) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(40495, "请选择要上传的压缩包");
        }
        String filename = file.getOriginalFilename();
        if (filename == null || (!filename.toLowerCase().endsWith(".zip"))) {
            throw new BusinessException(40496, "只支持 .zip 格式的压缩包");
        }
        if (file.getSize() > 20 * 1024 * 1024) {
            throw new BusinessException(40497, "压缩包大小不能超过 20MB");
        }

        // Use filename without extension as pack name if not provided
        String name = (packName == null || packName.isBlank())
                ? filename.replaceAll("(?i)\\.zip$", "").trim()
                : packName.trim();

        // Create the pack
        SaveStickerPackRequest packReq = new SaveStickerPackRequest();
        packReq.setName(name);
        packReq.setDescription("从压缩包导入");
        StickerPackView pack = create(packReq);
        long packId = pack.getId();

            int totalEntries = 0;
            int importedCount = 0;
            long totalUncompressedBytes = 0;

        // Save to temp file so we can retry with different charset
        File tempFile;
        try {
            tempFile = File.createTempFile("sticker-import-", ".zip");
        } catch (IOException e) {
            throw new BusinessException(40498, "创建临时文件失败: " + e.getMessage());
        }
        try {
            file.transferTo(tempFile);

            // Detect charset: try UTF-8 first, fall back to GBK for Windows-created zips
            Charset charset = java.nio.charset.StandardCharsets.UTF_8;
            try (ZipFile testZf = new ZipFile(tempFile, charset)) {
                // Actually test by reading the first entry name
                java.util.Enumeration<? extends ZipEntry> testEntries = testZf.entries();
                if (testEntries.hasMoreElements()) {
                    testEntries.nextElement().getName(); // throws if charset mismatch
                }
            } catch (java.nio.charset.MalformedInputException e) {
                charset = Charset.forName("GBK");
                log.info("UTF-8 failed on zip entry names, retrying with GBK charset");
            }

            try (ZipFile zf = new ZipFile(tempFile, charset)) {
                java.util.Enumeration<? extends ZipEntry> entries = zf.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry entry = entries.nextElement();
                    if (entry.isDirectory()) {
                        continue;
                    }
                    totalEntries++;
                    if (totalEntries > MAX_ZIP_ENTRIES) {
                        throw new BusinessException(40499, "压缩包文件数量不能超过 " + MAX_ZIP_ENTRIES);
                    }

                    String entryName = entry.getName();
                    // Skip macOS resource forks and hidden files
                    if (entryName.startsWith("__MACOSX/") || entryName.startsWith(".") || entryName.contains("/.")) {
                        continue;
                    }

                    String lowerName = entryName.toLowerCase();
                    if (!lowerName.endsWith(".png") && !lowerName.endsWith(".jpg")
                            && !lowerName.endsWith(".jpeg") && !lowerName.endsWith(".gif")
                            && !lowerName.endsWith(".webp")) {
                        log.debug("Skipped non-image entry: {}", entryName);
                        continue;
                    }

                    if (entry.getSize() > MAX_STICKER_SIZE) {
                        throw new BusinessException(40499, "压缩包内单个图片不能超过 10MB");
                    }

                    byte[] imageData;
                    try (InputStream entryIs = zf.getInputStream(entry)) {
                        imageData = BoundedUploadReader.read(entryIs, MAX_STICKER_SIZE, 40499,
                                "压缩包内单个图片不能超过 10MB");
                    }
                    if (imageData.length == 0) {
                        log.warn("Skipped empty image: {}", entryName);
                        continue;
                    }
                    totalUncompressedBytes += imageData.length;
                    if (totalUncompressedBytes > MAX_ZIP_UNCOMPRESSED_SIZE) {
                        throw new BusinessException(40499, "压缩包解压后的图片总大小不能超过 50MB");
                    }

                    // Detect content type
                    String contentType = "image/png";
                    if (lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg")) contentType = "image/jpeg";
                    else if (lowerName.endsWith(".gif")) contentType = "image/gif";
                    else if (lowerName.endsWith(".webp")) contentType = "image/webp";
                    contentType = UploadedImageValidator.validate(imageData, contentType, MAX_STICKER_SIZE);

                    // Derive sticker name from filename
                    String stickerName = entryName;
                    int lastSlash = stickerName.lastIndexOf('/');
                    if (lastSlash >= 0) stickerName = stickerName.substring(lastSlash + 1);
                    stickerName = stickerName.replaceAll("(?i)\\.(png|jpg|jpeg|gif|webp)$", "");
                    // Clean to safe identifier
                    String safeName = stickerName.toLowerCase().replaceAll("[^a-z0-9_\\-]", "_").replaceAll("_+", "_");
                    if (safeName.isBlank()) safeName = "img_" + importedCount;
                    // Ensure unique
                    String uniqueName = safeName;
                    int suffix = 1;
                    while (nameExists(uniqueName)) {
                        uniqueName = safeName + "_" + suffix++;
                    }

                    String displayName = stickerName.replaceAll("[_\\-]+", " ").trim();
                    if (displayName.isBlank()) displayName = "表情" + (importedCount + 1);

                    // Insert sticker with image data
                    OffsetDateTime now = OffsetDateTime.now();
                    final String finalName = uniqueName;
                    final String finalDisplayName = displayName;
                    final byte[] finalImageData = imageData;
                    final String finalContentType = contentType;
                    final int currentOrder = importedCount;
                    KeyHolder keyHolder = new GeneratedKeyHolder();
                    jdbcTemplate.update(connection -> {
                        PreparedStatement ps = connection.prepareStatement(
                                "INSERT INTO sticker(name, display_name, pack_id, image_data, content_type, file_size, enabled, sort_order, created_at, updated_at) " +
                                "VALUES (?, ?, ?, ?, ?, ?, 1, ?, ?, ?)",
                                Statement.RETURN_GENERATED_KEYS);
                        ps.setString(1, finalName);
                        ps.setString(2, finalDisplayName);
                        ps.setLong(3, packId);
                        ps.setBytes(4, finalImageData);
                        ps.setString(5, finalContentType);
                        ps.setLong(6, finalImageData.length);
                        ps.setInt(7, currentOrder);
                        ps.setTimestamp(8, Timestamp.from(now.toInstant()));
                        ps.setTimestamp(9, Timestamp.from(now.toInstant()));
                        return ps;
                    }, keyHolder);

                    importedCount++;
                }
            }
        } catch (IOException e) {
            throw new BusinessException(40498, "读取压缩包失败: " + e.getMessage());
        } finally {
            tempFile.delete();
        }

        // Set first image as pack cover
        if (importedCount > 0) {
            try {
                List<byte[]> firstImage = jdbcTemplate.queryForList(
                        "SELECT image_data FROM sticker WHERE pack_id = ? ORDER BY sort_order ASC, id ASC LIMIT 1",
                        byte[].class, packId);
                if (!firstImage.isEmpty() && firstImage.get(0) != null) {
                    jdbcTemplate.update(
                            "UPDATE sticker_pack SET cover_image_data = ?, cover_content_type = 'image/png', updated_at = NOW(3) WHERE id = ?",
                            firstImage.get(0), packId);
                }
            } catch (Exception ignored) {
            }
        }

        log.info("Imported zip: packId={}, packName={}, totalEntries={}, imported={}", packId, name, totalEntries, importedCount);

        Map<String, Object> result = new HashMap<>();
        result.put("pack", findById(packId));
        result.put("totalEntries", totalEntries);
        result.put("importedCount", importedCount);
        return result;
    }

    private boolean nameExists(String name) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sticker WHERE name = ?", Integer.class, name);
        return count != null && count > 0;
    }
}
