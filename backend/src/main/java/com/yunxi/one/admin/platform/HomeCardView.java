package com.yunxi.one.admin.platform;

import java.time.OffsetDateTime;

public class HomeCardView {
    private final Long id;
    private final int sortOrder;
    private final String cardType;
    private final String title;
    private final String description;
    private final boolean enabled;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;

    public HomeCardView(Long id, int sortOrder, String cardType, String title, String description, boolean enabled,
                        OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        this.id = id;
        this.sortOrder = sortOrder;
        this.cardType = cardType;
        this.title = title;
        this.description = description;
        this.enabled = enabled;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() { return id; }
    public int getSortOrder() { return sortOrder; }
    public String getCardType() { return cardType; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public boolean isEnabled() { return enabled; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
}