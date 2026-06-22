package com.yunxi.one.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class SendSmsCodeRequest {

    @NotBlank
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "format is invalid")
    private String phone;

    private String captchaId;
    private int captchaX;

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getCaptchaId() {
        return captchaId;
    }

    public void setCaptchaId(String captchaId) {
        this.captchaId = captchaId;
    }

    public int getCaptchaX() {
        return captchaX;
    }

    public void setCaptchaX(int captchaX) {
        this.captchaX = captchaX;
    }
}
