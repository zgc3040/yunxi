package com.yunxi.ai.common.security;

public class UserSession {

    private final Long userId;
    private final String token;

    public UserSession(Long userId, String token) {
        this.userId = userId;
        this.token = token;
    }

    public Long getUserId() {
        return userId;
    }

    public String getToken() {
        return token;
    }
}
