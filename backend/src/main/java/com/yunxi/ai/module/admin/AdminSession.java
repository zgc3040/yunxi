package com.yunxi.ai.module.admin;

public class AdminSession {

    private final String username;
    private final String token;

    public AdminSession(String username, String token) {
        this.username = username;
        this.token = token;
    }

    public String getUsername() {
        return username;
    }

    public String getToken() {
        return token;
    }
}
