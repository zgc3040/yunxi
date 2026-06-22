package com.yunxi.one.admin.model;

import java.time.OffsetDateTime;

public class ChatModelView {
    private final Long id;
    private final String modelKey;
    private final String displayName;
    private final String provider;
    private final String baseUrl;
    private final boolean apiKeyConfigured;
    private final boolean enabled;
    private final boolean defaultModel;
    private final OffsetDateTime updatedAt;

    public ChatModelView(Long id, String modelKey, String displayName, String provider, String baseUrl,
                         boolean apiKeyConfigured, boolean enabled, boolean defaultModel, OffsetDateTime updatedAt) {
        this.id = id;
        this.modelKey = modelKey;
        this.displayName = displayName;
        this.provider = provider;
        this.baseUrl = baseUrl;
        this.apiKeyConfigured = apiKeyConfigured;
        this.enabled = enabled;
        this.defaultModel = defaultModel;
        this.updatedAt = updatedAt;
    }

    public Long getId() { return id; }
    public String getModelKey() { return modelKey; }
    public String getDisplayName() { return displayName; }
    public String getProvider() { return provider; }
    public String getBaseUrl() { return baseUrl; }
    public boolean isApiKeyConfigured() { return apiKeyConfigured; }
    public boolean isEnabled() { return enabled; }
    public boolean isDefaultModel() { return defaultModel; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
}
