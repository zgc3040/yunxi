package com.yunxi.ai.module.admin;

public interface AdminTokenStore {

    void save(String token, String username, long ttlMillis);

    AdminSession get(String token);

    void remove(String token);
}
