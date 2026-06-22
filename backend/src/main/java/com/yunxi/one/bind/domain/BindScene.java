package com.yunxi.one.bind.domain;

import java.time.OffsetDateTime;

public class BindScene {

    private final String sceneId;
    private final Long userId;
    private final Long roleId;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime expiresAt;
    private BindStatus status;
    private String wechatOpenid;
    private OffsetDateTime boundAt;
    private String message;

    public BindScene(String sceneId, Long userId, Long roleId, OffsetDateTime createdAt, OffsetDateTime expiresAt) {
        this.sceneId = sceneId;
        this.userId = userId;
        this.roleId = roleId;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.status = BindStatus.PENDING;
    }

    public String getSceneId() {
        return sceneId;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getRoleId() {
        return roleId;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getExpiresAt() {
        return expiresAt;
    }

    public BindStatus getStatus() {
        return status;
    }

    public void setStatus(BindStatus status) {
        this.status = status;
    }

    public String getWechatOpenid() {
        return wechatOpenid;
    }

    public void setWechatOpenid(String wechatOpenid) {
        this.wechatOpenid = wechatOpenid;
    }

    public OffsetDateTime getBoundAt() {
        return boundAt;
    }

    public void setBoundAt(OffsetDateTime boundAt) {
        this.boundAt = boundAt;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public boolean isExpired(OffsetDateTime now) {
        return now.isAfter(expiresAt);
    }
}
