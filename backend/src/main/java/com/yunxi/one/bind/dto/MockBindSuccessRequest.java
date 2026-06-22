package com.yunxi.one.bind.dto;

import jakarta.validation.constraints.NotBlank;

public class MockBindSuccessRequest {

    @NotBlank
    private String sceneId;

    private String wechatOpenid;

    public String getSceneId() {
        return sceneId;
    }

    public void setSceneId(String sceneId) {
        this.sceneId = sceneId;
    }

    public String getWechatOpenid() {
        return wechatOpenid;
    }

    public void setWechatOpenid(String wechatOpenid) {
        this.wechatOpenid = wechatOpenid;
    }
}
