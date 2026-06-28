package com.yunxi.one.role.dto;

import com.yunxi.one.role.domain.UserRoleConfig;

public class UserRoleConfigView {

    private final Long roleId;
    private final String customSystemPrompt;
    private final String customCharacterConfig;
    private final boolean hasCustomConfig;

    public UserRoleConfigView(Long roleId, String customSystemPrompt, String customCharacterConfig,
                              boolean hasCustomConfig) {
        this.roleId = roleId;
        this.customSystemPrompt = customSystemPrompt;
        this.customCharacterConfig = customCharacterConfig;
        this.hasCustomConfig = hasCustomConfig;
    }

    public static UserRoleConfigView from(UserRoleConfig config, Long roleId) {
        if (config == null) {
            return new UserRoleConfigView(roleId, null, null, false);
        }
        return new UserRoleConfigView(roleId, config.getCustomSystemPrompt(),
                config.getCustomCharacterConfig(), true);
    }

    public Long getRoleId() {
        return roleId;
    }

    public String getCustomSystemPrompt() {
        return customSystemPrompt;
    }

    public String getCustomCharacterConfig() {
        return customCharacterConfig;
    }

    public boolean isHasCustomConfig() {
        return hasCustomConfig;
    }
}
