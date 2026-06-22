package com.yunxi.one.auth.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;

public class AdminLoginResponse {

    private final String token;
    private final UserView user;

    public AdminLoginResponse(String token, UserView user) {
        this.token = token;
        this.user = user;
    }

    @JsonIgnore
    public String getToken() {
        return token;
    }

    public UserView getUser() {
        return user;
    }
}
