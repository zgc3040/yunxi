package com.yunxi.one.bind.domain;

import java.time.OffsetDateTime;

public class UserWechatBind {

    private final Long userId;
    private final String wechatOpenid;
    private final Long roleId;
    private final String sceneId;
    private final OffsetDateTime boundAt;

    public UserWechatBind(Long userId, String wechatOpenid, Long roleId, String sceneId, OffsetDateTime boundAt) {
        this.userId = userId;
        this.wechatOpenid = wechatOpenid;
        this.roleId = roleId;
        this.sceneId = sceneId;
        this.boundAt = boundAt;
    }

    public Long getUserId() {
        return userId;
    }

    public String getWechatOpenid() {
        return wechatOpenid;
    }

    public Long getRoleId() {
        return roleId;
    }

    public String getSceneId() {
        return sceneId;
    }

    public OffsetDateTime getBoundAt() {
        return boundAt;
    }
}
