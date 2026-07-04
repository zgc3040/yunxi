package com.yunxi.ai.module.auth.dto;

public class AccountStatusResponse {

    private Boolean exists;
    private Boolean email;

    public AccountStatusResponse() {
    }

    public AccountStatusResponse(Boolean exists, Boolean email) {
        this.exists = exists;
        this.email = email;
    }

    public Boolean getExists() {
        return exists;
    }

    public void setExists(Boolean exists) {
        this.exists = exists;
    }

    public Boolean getEmail() {
        return email;
    }

    public void setEmail(Boolean email) {
        this.email = email;
    }
}
