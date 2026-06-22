package com.yunxi.one.role.dto;

import com.yunxi.one.role.domain.AiRole;

import java.util.List;

public class CustomRoleEditView {

    private final String name;
    private final String avatarUrl;
    private final String description;
    private final List<String> tags;
    private final String personality;
    private final String background;
    private final String relationship;
    private final String speakingStyle;
    private final String boundaries;
    private final boolean activeMessageEnabled;

    private CustomRoleEditView(AiRole role, RoleCharacterProfile.Values profile) {
        this.name = role.getName();
        this.avatarUrl = role.getAvatarUrl();
        this.description = role.getDescription();
        this.tags = RoleSummaryView.splitTags(role.getTags());
        this.personality = profile.personality();
        this.background = profile.background();
        this.relationship = profile.relationship();
        this.speakingStyle = profile.speakingStyle();
        this.boundaries = profile.boundaries();
        this.activeMessageEnabled = profile.activeMessageEnabled();
    }

    public static CustomRoleEditView from(AiRole role) {
        return new CustomRoleEditView(role, RoleCharacterProfile.from(role.getCharacterConfig()));
    }

    public String getName() { return name; }
    public String getAvatarUrl() { return avatarUrl; }
    public String getDescription() { return description; }
    public List<String> getTags() { return tags; }
    public String getPersonality() { return personality; }
    public String getBackground() { return background; }
    public String getRelationship() { return relationship; }
    public String getSpeakingStyle() { return speakingStyle; }
    public String getBoundaries() { return boundaries; }
    public boolean isActiveMessageEnabled() { return activeMessageEnabled; }
}
