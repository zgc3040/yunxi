package com.yunxi.one.admin.sticker;

import java.time.OffsetDateTime;

public class StickerPackView {

    private final Long id;
    private final String name;
    private final String description;
    private final boolean hasCover;
    private final String coverContentType;
    private final boolean enabled;
    private final boolean userVisible;
    private final int sortOrder;
    private int stickerCount;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;

    public StickerPackView(Long id, String name, String description, boolean hasCover,
                            String coverContentType, boolean enabled, boolean userVisible,
                            int sortOrder, int stickerCount,
                            OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.hasCover = hasCover;
        this.coverContentType = coverContentType;
        this.enabled = enabled;
        this.userVisible = userVisible;
        this.sortOrder = sortOrder;
        this.stickerCount = stickerCount;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public boolean isHasCover() { return hasCover; }
    public String getCoverContentType() { return coverContentType; }
    public boolean isEnabled() { return enabled; }
    public boolean isUserVisible() { return userVisible; }
    public int getSortOrder() { return sortOrder; }
    public int getStickerCount() { return stickerCount; }
    public void setStickerCount(int stickerCount) { this.stickerCount = stickerCount; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
}
