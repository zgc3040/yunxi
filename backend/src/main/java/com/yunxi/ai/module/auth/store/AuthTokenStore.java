package com.yunxi.ai.module.auth.store;

public interface AuthTokenStore {

    void save(String token, Long userId, long ttlMillis);

    Long getUserId(String token);

    void remove(String token);
}
