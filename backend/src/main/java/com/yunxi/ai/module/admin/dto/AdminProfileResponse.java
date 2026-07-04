package com.yunxi.ai.module.admin.dto;

public class AdminProfileResponse {

    private String username;

    public AdminProfileResponse() {
    }

    public AdminProfileResponse(String username) {
        this.username = username;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }
}
