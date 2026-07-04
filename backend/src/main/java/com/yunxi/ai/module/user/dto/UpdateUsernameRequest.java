package com.yunxi.ai.module.user.dto;

import javax.validation.constraints.NotBlank;

public class UpdateUsernameRequest {

    @NotBlank(message = "用户名不能为空")
    private String username;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }
}
