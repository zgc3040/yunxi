package com.yunxi.one.auth.domain;

import java.time.OffsetDateTime;

public class AuthSession {

    private final String token;
    private final Long userId;
    private final OffsetDateTime expiresAt;

    public AuthSession(String token, Long userId, OffsetDateTime expiresAt) {
        this.token = token;
        this.userId = userId;
        this.expiresAt = expiresAt;
    }

    public String getToken() {
        return token;
    }

    public Long getUserId() {
        return userId;
    }

    public OffsetDateTime getExpiresAt() {
        return expiresAt;
    }

    public boolean isExpired(OffsetDateTime now) {
        return !expiresAt.isAfter(now);
    }
}
