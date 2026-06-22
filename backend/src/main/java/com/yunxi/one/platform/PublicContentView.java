package com.yunxi.one.platform;

import java.time.OffsetDateTime;

public class PublicContentView {
    private final String title;
    private final String content;
    private final OffsetDateTime updatedAt;

    public PublicContentView(String title, String content, OffsetDateTime updatedAt) {
        this.title = title;
        this.content = content;
        this.updatedAt = updatedAt;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }
}
