package com.yunxi.one.role.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CustomRoleRequest {

    @NotBlank
    @Size(max = 100)
    private String name;

    @Size(max = 500)
    private String avatarUrl;

    @Size(max = 1000)
    private String description;

    @Size(max = 500)
    private String tags;

    @Size(max = 800)
    private String personality;

    @Size(max = 1200)
    private String background;

    @Size(max = 500)
    private String relationship;

    @Size(max = 800)
    private String speakingStyle;

    @Size(max = 800)
    private String boundaries;

    private Boolean submitReview;
    private Boolean activeMessageEnabled;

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

    public String getPersonality() {
        return personality;
    }

    public void setPersonality(String personality) {
        this.personality = personality;
    }

    public String getBackground() {
        return background;
    }

    public void setBackground(String background) {
        this.background = background;
    }

    public String getRelationship() {
        return relationship;
    }

    public void setRelationship(String relationship) {
        this.relationship = relationship;
    }

    public String getSpeakingStyle() {
        return speakingStyle;
    }

    public void setSpeakingStyle(String speakingStyle) {
        this.speakingStyle = speakingStyle;
    }

    public String getBoundaries() {
        return boundaries;
    }

    public void setBoundaries(String boundaries) {
        this.boundaries = boundaries;
    }

    public Boolean getSubmitReview() {
        return submitReview;
    }

    public void setSubmitReview(Boolean submitReview) {
        this.submitReview = submitReview;
    }

    public Boolean getActiveMessageEnabled() {
        return activeMessageEnabled;
    }

    public void setActiveMessageEnabled(Boolean activeMessageEnabled) {
        this.activeMessageEnabled = activeMessageEnabled;
    }
}
