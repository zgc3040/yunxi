package com.yunxi.ai.module.admin.dto;

import javax.validation.constraints.NotBlank;

public class AdminProfileUpdateRequest {

    @NotBlank(message = "管理员账号不能为空")
    private String username;

    private String oldPassword;
    private String newPassword;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getOldPassword() {
        return oldPassword;
    }

    public void setOldPassword(String oldPassword) {
        this.oldPassword = oldPassword;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }
}
