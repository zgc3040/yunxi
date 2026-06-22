package com.yunxi.one.admin.sticker;

import java.time.OffsetDateTime;

public class StickerView {

    private final Long id;
    private final String name;
    private final String displayName;
    private final Long packId;
    private final boolean hasImage;
    private final String contentType;
    private final long fileSize;
    private final boolean enabled;
    private final int sortOrder;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;

    public StickerView(Long id, String name, String displayName, Long packId, boolean hasImage,
                        String contentType, long fileSize, boolean enabled, int sortOrder,
                        OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        this.id = id;
        this.name = name;
        this.displayName = displayName;
        this.packId = packId;
        this.hasImage = hasImage;
        this.contentType = contentType;
        this.fileSize = fileSize;
        this.enabled = enabled;
        this.sortOrder = sortOrder;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDisplayName() { return displayName; }
    public Long getPackId() { return packId; }
    public boolean isHasImage() { return hasImage; }

    public String getContentType() {
        return contentType;
    }

    public long getFileSize() {
        return fileSize;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }
}
