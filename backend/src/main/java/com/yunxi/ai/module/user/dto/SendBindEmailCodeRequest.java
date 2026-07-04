package com.yunxi.ai.module.user.dto;

import javax.validation.constraints.NotBlank;

public class SendBindEmailCodeRequest {

    @NotBlank(message = "邮箱不能为空")
    private String email;

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
