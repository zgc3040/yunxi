package com.yunxi.one.bind.dto;

import java.time.OffsetDateTime;

public class BindStatusResponse {

    private final String sceneId;
    private final String status;
    private final Long roleId;
    private final String wechatOpenid;
    private final int remainingSeconds;
    private final OffsetDateTime boundAt;
    private final String message;

    public BindStatusResponse(String sceneId, String status, Long roleId, String wechatOpenid,
                              int remainingSeconds, OffsetDateTime boundAt, String message) {
        this.sceneId = sceneId;
        this.status = status;
        this.roleId = roleId;
        this.wechatOpenid = wechatOpenid;
        this.remainingSeconds = remainingSeconds;
        this.boundAt = boundAt;
        this.message = message;
    }

    public String getSceneId() {
        return sceneId;
    }

    public String getStatus() {
        return status;
    }

    public Long getRoleId() {
        return roleId;
    }

    public String getWechatOpenid() {
        return wechatOpenid;
    }

    public int getRemainingSeconds() {
        return remainingSeconds;
    }

    public OffsetDateTime getBoundAt() {
        return boundAt;
    }

    public String getMessage() {
        return message;
    }
}
