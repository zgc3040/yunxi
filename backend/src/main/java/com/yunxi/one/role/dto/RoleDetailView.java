package com.yunxi.one.role.dto;

import com.yunxi.one.role.domain.AiRole;

import java.util.List;

public class RoleDetailView {

    private final String name;
    private final String avatarUrl;
    private final String description;
    private final List<String> tags;
    private final boolean ownedByCurrentUser;
    private final String personality;
    private final String background;
    private final String relationship;
    private final String speakingStyle;
    private final boolean activeMessageEnabled;

    public RoleDetailView(String name, String avatarUrl, String description, List<String> tags,
                          boolean ownedByCurrentUser, String personality, String background,
                          String relationship, String speakingStyle,
                          boolean activeMessageEnabled) {
        this.name = name;
        this.avatarUrl = avatarUrl;
        this.description = description;
        this.tags = tags;
        this.ownedByCurrentUser = ownedByCurrentUser;
        this.personality = personality;
        this.background = background;
        this.relationship = relationship;
        this.speakingStyle = speakingStyle;
        this.activeMessageEnabled = activeMessageEnabled;
    }

    public static RoleDetailView from(AiRole role, Long currentUserId) {
        RoleCharacterProfile.Values profile = RoleCharacterProfile.from(role.getCharacterConfig());
        return new RoleDetailView(role.getName(), role.getAvatarUrl(), role.getDescription(),
                RoleSummaryView.splitTags(role.getTags()),
                currentUserId != null && currentUserId.equals(role.getCreatorUserId()),
                profile.personality(), profile.background(), profile.relationship(), profile.speakingStyle(),
                profile.activeMessageEnabled());
    }

    public static RoleDetailView from(AiRole role) {
        return from(role, null);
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

    public boolean isOwnedByCurrentUser() {
        return ownedByCurrentUser;
    }

    public String getPersonality() {
        return personality;
    }

    public String getBackground() {
        return background;
    }

    public String getRelationship() {
        return relationship;
    }

    public String getSpeakingStyle() {
        return speakingStyle;
    }

    public boolean isActiveMessageEnabled() {
        return activeMessageEnabled;
    }

}
