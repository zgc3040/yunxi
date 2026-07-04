package com.yunxi.ai.module.admin;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class InMemoryAdminTokenStore implements AdminTokenStore {

    private final Map<String, TokenValue> tokens = new ConcurrentHashMap<String, TokenValue>();

    @Override
    public void save(String token, String username, long ttlMillis) {
        tokens.put(token, new TokenValue(username, System.currentTimeMillis() + ttlMillis));
    }

    @Override
    public AdminSession get(String token) {
        TokenValue value = tokens.get(token);
        if (value == null) {
            return null;
        }
        if (value.expireAt < System.currentTimeMillis()) {
            tokens.remove(token);
            return null;
        }
        return new AdminSession(value.username, token);
    }

    @Override
    public void remove(String token) {
        tokens.remove(token);
    }

    private static class TokenValue {
        private final String username;
        private final long expireAt;

        private TokenValue(String username, long expireAt) {
            this.username = username;
            this.expireAt = expireAt;
        }
    }
}
