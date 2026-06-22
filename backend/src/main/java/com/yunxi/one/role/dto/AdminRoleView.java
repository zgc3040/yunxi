package com.yunxi.one.role.dto;

import com.yunxi.one.role.domain.AiRole;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public class AdminRoleView {

    private final Long id;
    private final String name;
    private final String avatarUrl;
    private final String description;
    private final List<String> tags;
    private final Long creatorUserId;
    private final String creatorPhone;
    private final String roleSource;
    private final String visibility;
    private final String reviewStatus;
    private final String systemPrompt;
    private final String characterConfig;
    private final String modelName;
    private final BigDecimal temperature;
    private final BigDecimal topP;
    private final Integer maxTokens;
    private final int promptVersion;
    private final boolean enabled;
    private final int sortOrder;
    private final OffsetDateTime updatedAt;

    public AdminRoleView(AiRole role) {
        this(role, null);
    }

    public AdminRoleView(AiRole role, String creatorPhone) {
        this.id = role.getId();
        this.name = role.getName();
        this.avatarUrl = role.getAvatarUrl();
        this.description = role.getDescription();
        this.tags = RoleSummaryView.splitTags(role.getTags());
        this.creatorUserId = role.getCreatorUserId();
        this.creatorPhone = creatorPhone;
        this.roleSource = role.getRoleSource().name();
        this.visibility = role.getVisibility().name();
        this.reviewStatus = role.getReviewStatus().name();
        this.systemPrompt = role.getSystemPrompt();
        this.characterConfig = role.getCharacterConfig();
        this.modelName = role.getModelName();
        this.temperature = role.getTemperature();
        this.topP = role.getTopP();
        this.maxTokens = role.getMaxTokens();
        this.promptVersion = role.getPromptVersion();
        this.enabled = role.isEnabled();
        this.sortOrder = role.getSortOrder();
        this.updatedAt = role.getUpdatedAt();
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public String getDescription() {
        return description;
    }

    public List<String> getTags() {
        return tags;
    }

    public Long getCreatorUserId() {
        return creatorUserId;
    }

    public String getCreatorPhone() {
        return creatorPhone;
    }

    public String getRoleSource() {
        return roleSource;
    }

    public String getVisibility() {
        return visibility;
    }

    public String getReviewStatus() {
        return reviewStatus;
    }

    public String getSystemPrompt() {
        return systemPrompt;
    }

    public String getCharacterConfig() {
        return characterConfig;
    }

    public String getModelName() {
        return modelName;
    }

    public BigDecimal getTemperature() {
        return temperature;
    }

    public BigDecimal getTopP() {
        return topP;
    }

    public Integer getMaxTokens() {
        return maxTokens;
    }

    public int getPromptVersion() {
        return promptVersion;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }
}
