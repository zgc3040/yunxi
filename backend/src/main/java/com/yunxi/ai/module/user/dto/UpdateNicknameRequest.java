package com.yunxi.ai.module.user.dto;

import javax.validation.constraints.NotBlank;

public class UpdateNicknameRequest {

    @NotBlank(message = "昵称不能为空")
    private String nickname;

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }
}
