package com.yunxi.one.admin.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SaveChatModelRequest {
    @NotBlank
    @Size(max = 100)
    private String modelKey;
    @NotBlank
    @Size(max = 100)
    private String displayName;
    @Size(max = 60)
    private String provider;
    @Size(max = 500)
    private String baseUrl;
    @Size(max = 500)
    private String apiKey;
    private Boolean enabled;
    private Boolean defaultModel;

    public String getModelKey() { return modelKey; }
    public void setModelKey(String modelKey) { this.modelKey = modelKey; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }
    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }
    public Boolean getEnabled() { return enabled; }
    public void setEnabled(Boolean enabled) { this.enabled = enabled; }
    public Boolean getDefaultModel() { return defaultModel; }
    public void setDefaultModel(Boolean defaultModel) { this.defaultModel = defaultModel; }
}
