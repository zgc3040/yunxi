package com.yunxi.one.bind.dto;

import jakarta.validation.constraints.NotBlank;

public class CreateBindQrCodeRequest {

    @NotBlank
    private String roleKey;

    public String getRoleKey() {
        return roleKey;
    }

    public void setRoleKey(String roleKey) {
        this.roleKey = roleKey;
    }
}
