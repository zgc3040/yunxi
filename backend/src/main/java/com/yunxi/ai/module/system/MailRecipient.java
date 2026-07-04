package com.yunxi.ai.module.system;

public class MailRecipient {

    private String username;
    private String email;

    public MailRecipient(String username, String email) {
        this.username = username;
        this.email = email;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }
}
