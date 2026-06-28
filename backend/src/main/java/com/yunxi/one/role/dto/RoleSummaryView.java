package com.yunxi.one.role.dto;

import com.yunxi.one.role.domain.AiRole;

import java.util.Arrays;
import java.util.List;

public class RoleSummaryView {

    private final String roleKey;
    private final String name;
    private final String avatarUrl;
    private final String description;
    private final List<String> tags;
    private final boolean ownedByCurrentUser;
    private final String bindStatus; // "ACTIVE", "INACTIVE", or null

    public RoleSummaryView(String roleKey, String name, String avatarUrl, String description,
                           List<String> tags, boolean ownedByCurrentUser, String bindStatus) {
        this.roleKey = roleKey;
        this.name = name;
        this.avatarUrl = avatarUrl;
        this.description = description;
        this.tags = tags;
        this.ownedByCurrentUser = ownedByCurrentUser;
        this.bindStatus = bindStatus;
    }

    public static RoleSummaryView from(AiRole role, Long currentUserId) {
        return new RoleSummaryView(role.getPublicId(), role.getName(), role.getAvatarUrl(), role.getDescription(),
                splitTags(role.getTags()), currentUserId != null && currentUserId.equals(role.getCreatorUserId()), null);
    }

    public static RoleSummaryView from(AiRole role, Long currentUserId, String bindStatus) {
        return new RoleSummaryView(role.getPublicId(), role.getName(), role.getAvatarUrl(), role.getDescription(),
                splitTags(role.getTags()), currentUserId != null && currentUserId.equals(role.getCreatorUserId()), bindStatus);
    }

    public static RoleSummaryView from(AiRole role) {
        return from(role, null);
    }

    static List<String> splitTags(String tags) {
        if (tags == null || tags.isBlank()) {
            return List.of();
        }
        return Arrays.stream(tags.split(","))
                .map(String::trim)
                .filter(tag -> !tag.isBlank())
                .toList();
    }

    public String getRoleKey() {
        return roleKey;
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

    public String getBindStatus() {
        return bindStatus;
    }

}
