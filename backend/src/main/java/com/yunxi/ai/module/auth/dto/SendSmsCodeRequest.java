package com.yunxi.ai.module.auth.dto;

import javax.validation.constraints.NotBlank;

public class SendSmsCodeRequest {

    @NotBlank(message = "手机号不能为空")
    private String mobile;

    private String captchaId;

    private String captchaCode;

    public String getMobile() {
        return mobile;
    }

    public void setMobile(String mobile) {
        this.mobile = mobile;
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
