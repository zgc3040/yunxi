package com.yunxi.one.role.dto;

public class UserRoleConfigRequest {

    private String customSystemPrompt;
    private String customCharacterConfig;

    public String getCustomSystemPrompt() {
        return customSystemPrompt;
    }

    public void setCustomSystemPrompt(String customSystemPrompt) {
        this.customSystemPrompt = customSystemPrompt;
    }

    public String getCustomCharacterConfig() {
        return customCharacterConfig;
    }

    public void setCustomCharacterConfig(String customCharacterConfig) {
        this.customCharacterConfig = customCharacterConfig;
    }
}
