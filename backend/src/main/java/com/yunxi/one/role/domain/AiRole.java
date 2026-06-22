package com.yunxi.one.role.domain;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public class AiRole {

    private final Long id;
    private String publicId;
    private String name;
    private String avatarUrl;
    private String description;
    private String tags;
    private Long creatorUserId;
    private RoleSource roleSource;
    private RoleVisibility visibility;
    private RoleReviewStatus reviewStatus;
    private String systemPrompt;
    private String characterConfig;
    private String modelName;
    private BigDecimal temperature;
    private BigDecimal topP;
    private Integer maxTokens;
    private int promptVersion;
    private boolean enabled;
    private int sortOrder;
    private final OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public AiRole(Long id, String name, OffsetDateTime now) {
        this.id = id;
        this.publicId = UUID.randomUUID().toString();
        this.name = name;
        this.roleSource = RoleSource.PLATFORM;
        this.visibility = RoleVisibility.PUBLIC;
        this.reviewStatus = RoleReviewStatus.NONE;
        this.modelName = "mimo-v2.5-pro";
        this.temperature = new BigDecimal("0.80");
        this.topP = new BigDecimal("0.90");
        this.maxTokens = 1200;
        this.promptVersion = 1;
        this.enabled = true;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public Long getId() {
        return id;
    }

    public String getPublicId() {
        return publicId;
    }

    public void setPublicId(String publicId) {
        this.publicId = publicId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getTags() {
        return tags;
    }

    public void setTags(String tags) {
        this.tags = tags;
    }

    public Long getCreatorUserId() {
        return creatorUserId;
    }

    public void setCreatorUserId(Long creatorUserId) {
        this.creatorUserId = creatorUserId;
    }

    public RoleSource getRoleSource() {
        return roleSource;
    }

    public void setRoleSource(RoleSource roleSource) {
        this.roleSource = roleSource;
    }

    public RoleVisibility getVisibility() {
        return visibility;
    }

    public void setVisibility(RoleVisibility visibility) {
        this.visibility = visibility;
    }

    public RoleReviewStatus getReviewStatus() {
        return reviewStatus;
    }

    public void setReviewStatus(RoleReviewStatus reviewStatus) {
        this.reviewStatus = reviewStatus;
    }

    public String getSystemPrompt() {
        return systemPrompt;
    }

    public void setSystemPrompt(String systemPrompt) {
        this.systemPrompt = systemPrompt;
    }

    public String getCharacterConfig() {
        return characterConfig;
    }

    public void setCharacterConfig(String characterConfig) {
        this.characterConfig = characterConfig;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }

    public BigDecimal getTemperature() {
        return temperature;
    }

    public void setTemperature(BigDecimal temperature) {
        this.temperature = temperature;
    }

    public BigDecimal getTopP() {
        return topP;
    }

    public void setTopP(BigDecimal topP) {
        this.topP = topP;
    }

    public Integer getMaxTokens() {
        return maxTokens;
    }

    public void setMaxTokens(Integer maxTokens) {
        this.maxTokens = maxTokens;
    }

    public int getPromptVersion() {
        return promptVersion;
    }

    public void increasePromptVersion() {
        this.promptVersion += 1;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void touch(OffsetDateTime now) {
        this.updatedAt = now;
    }
}
