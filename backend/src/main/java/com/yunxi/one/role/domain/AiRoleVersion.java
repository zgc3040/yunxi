package com.yunxi.one.role.domain;

import java.time.OffsetDateTime;

public class AiRoleVersion {

    private final Long id;
    private final Long roleId;
    private final int version;
    private final String systemPrompt;
    private final String characterConfig;
    private final String changeReason;
    private final Long createdBy;
    private final OffsetDateTime createdAt;

    public AiRoleVersion(Long id, Long roleId, int version, String systemPrompt, String characterConfig,
                         String changeReason, Long createdBy, OffsetDateTime createdAt) {
        this.id = id;
        this.roleId = roleId;
        this.version = version;
        this.systemPrompt = systemPrompt;
        this.characterConfig = characterConfig;
        this.changeReason = changeReason;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Long getRoleId() {
        return roleId;
    }

    public int getVersion() {
        return version;
    }

    public String getSystemPrompt() {
        return systemPrompt;
    }

    public String getCharacterConfig() {
        return characterConfig;
    }

    public String getChangeReason() {
        return changeReason;
    }

    public Long getCreatedBy() {
        return createdBy;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}
