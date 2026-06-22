package com.yunxi.one.quota.domain;

import java.time.OffsetDateTime;

public class QuotaDeductLog {

    private final Long id;
    private final String eventId;
    private final Long userId;
    private final String wechatOpenid;
    private final Long roleId;
    private final int deductCount;
    private final Integer beforeQuota;
    private final Integer afterQuota;
    private final String status;
    private final String failReason;
    private final OffsetDateTime createdAt;

    public QuotaDeductLog(Long id, String eventId, Long userId, String wechatOpenid, Long roleId, int deductCount,
                          Integer beforeQuota, Integer afterQuota, String status, String failReason,
                          OffsetDateTime createdAt) {
        this.id = id;
        this.eventId = eventId;
        this.userId = userId;
        this.wechatOpenid = wechatOpenid;
        this.roleId = roleId;
        this.deductCount = deductCount;
        this.beforeQuota = beforeQuota;
        this.afterQuota = afterQuota;
        this.status = status;
        this.failReason = failReason;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getEventId() {
        return eventId;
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

    public int getDeductCount() {
        return deductCount;
    }

    public Integer getBeforeQuota() {
        return beforeQuota;
    }

    public Integer getAfterQuota() {
        return afterQuota;
    }

    public String getStatus() {
        return status;
    }

    public String getFailReason() {
        return failReason;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}
