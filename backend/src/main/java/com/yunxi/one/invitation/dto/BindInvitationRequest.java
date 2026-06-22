package com.yunxi.one.invitation.dto;

import jakarta.validation.constraints.NotBlank;

public class BindInvitationRequest {

    @NotBlank(message = "邀请码不能为空")
    private String inviteCode;

    public String getInviteCode() {
        return inviteCode;
    }

    public void setInviteCode(String inviteCode) {
        this.inviteCode = inviteCode;
    }
}
