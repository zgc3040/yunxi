package com.yunxi.one.quota.dto;

import com.yunxi.one.quota.domain.QuotaDeductLog;

import java.time.OffsetDateTime;

public class QuotaDeductLogView {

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
    private String userPhone;
    private String roleName;

    public QuotaDeductLogView(QuotaDeductLog log) {
        this.id = log.getId();
        this.eventId = log.getEventId();
        this.userId = log.getUserId();
        this.wechatOpenid = log.getWechatOpenid();
        this.roleId = log.getRoleId();
        this.deductCount = log.getDeductCount();
        this.beforeQuota = log.getBeforeQuota();
        this.afterQuota = log.getAfterQuota();
        this.status = log.getStatus();
        this.failReason = log.getFailReason();
        this.createdAt = log.getCreatedAt();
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

    public void setUserPhone(String userPhone) { this.userPhone = userPhone; }
    public String getUserPhone() { return userPhone; }

    public void setRoleName(String roleName) { this.roleName = roleName; }
    public String getRoleName() { return roleName; }
}
