package com.yunxi.one.common.security;

public class CurrentUser {

    private final Long userId;
    private final UserRole role;
    private final String phone;

    public CurrentUser(Long userId, UserRole role, String phone) {
        this.userId = userId;
        this.role = role;
        this.phone = phone;
    }

    public Long getUserId() {
        return userId;
    }

    public UserRole getRole() {
        return role;
    }

    public String getPhone() {
        return phone;
    }

    public boolean isAdmin() {
        return role == UserRole.ADMIN;
    }
}
