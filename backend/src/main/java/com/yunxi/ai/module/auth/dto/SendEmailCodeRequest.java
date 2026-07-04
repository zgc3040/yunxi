package com.yunxi.ai.module.auth.dto;

import javax.validation.constraints.NotBlank;

public class SendEmailCodeRequest {

    @NotBlank(message = "邮箱不能为空")
    private String email;

    private String captchaId;

    private String captchaCode;

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getCaptchaId() {
        return captchaId;
    }

    public void setCaptchaId(String captchaId) {
        this.captchaId = captchaId;
    }

    public String getCaptchaCode() {
        return captchaCode;
    }

    public void setCaptchaCode(String captchaCode) {
        this.captchaCode = captchaCode;
    }
}
