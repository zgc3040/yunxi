package com.yunxi.one.auth.domain;

import com.yunxi.one.common.security.UserRole;

import java.time.OffsetDateTime;

public class UserAccount {

    private final Long id;
    private final String phone;
    private final String username;
    private final String passwordHash;
    private final String nickname;
    private final UserRole role;
    private final String registerSource;
    private final int status;
    private boolean youthMode;
    private boolean stickerEnabled = false;
    private final OffsetDateTime createdAt;
    private OffsetDateTime lastLoginAt;

    public UserAccount(Long id, String phone, String username, String passwordHash, String nickname, UserRole role,
                       String registerSource, int status, OffsetDateTime createdAt) {
        this.id = id;
        this.phone = phone;
        this.username = username;
        this.passwordHash = passwordHash;
        this.nickname = nickname;
        this.role = role;
        this.registerSource = registerSource;
        this.status = status;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getPhone() {
        return phone;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getNickname() {
        return nickname;
    }

    public UserRole getRole() {
        return role;
    }

    public String getRegisterSource() {
        return registerSource;
    }

    public int getStatus() {
        return status;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getLastLoginAt() {
        return lastLoginAt;
    }

    public void setLastLoginAt(OffsetDateTime lastLoginAt) {
        this.lastLoginAt = lastLoginAt;
    }

    public boolean isYouthMode() {
        return youthMode;
    }

    public void setYouthMode(boolean youthMode) {
        this.youthMode = youthMode;
    }

    public boolean isStickerEnabled() {
        return stickerEnabled;
    }

    public void setStickerEnabled(boolean stickerEnabled) {
        this.stickerEnabled = stickerEnabled;
    }

    public boolean isAdmin() {
        return role == UserRole.ADMIN;
    }
}
