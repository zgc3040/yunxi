package com.yunxi.one.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class ChangePhoneVerifyRequest {

    @NotBlank
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "format is invalid")
    private String phone;

    @NotBlank
    @Pattern(regexp = "^\\d{6}$", message = "must be 6 digits")
    private String code;

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }
}
