package com.yunxi.one.admin.platform;

import java.time.OffsetDateTime;

public class AnnouncementView {
    private final Long id;
    private final String title;
    private final String content;
    private final boolean enabled;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;

    public AnnouncementView(Long id, String title, String content, boolean enabled, OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.enabled = enabled;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public boolean isEnabled() { return enabled; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
}
