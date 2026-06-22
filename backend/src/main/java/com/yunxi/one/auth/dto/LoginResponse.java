package com.yunxi.one.auth.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;

public class LoginResponse {

    private final String token;
    private final boolean newUser;
    private final UserView user;
    private final QuotaView quota;

    public LoginResponse(String token, boolean newUser, UserView user, QuotaView quota) {
        this.token = token;
        this.newUser = newUser;
        this.user = user;
        this.quota = quota;
    }

    @JsonIgnore
    public String getToken() {
        return token;
    }

    public boolean isNewUser() {
        return newUser;
    }

    public UserView getUser() {
        return user;
    }

    public QuotaView getQuota() {
        return quota;
    }
}
