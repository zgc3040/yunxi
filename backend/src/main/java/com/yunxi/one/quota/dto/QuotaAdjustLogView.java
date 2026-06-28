package com.yunxi.one.quota.dto;

import com.yunxi.one.quota.domain.QuotaAdjustLog;

import java.time.OffsetDateTime;

public class QuotaAdjustLogView {

    private final Long id;
    private final Long userId;
    private final Long operatorId;
    private final int delta;
    private final int beforeQuota;
    private final int afterQuota;
    private final String reason;
    private final OffsetDateTime createdAt;
    private String userPhone;
    private String userNickname;
    private String operatorPhone;

    public QuotaAdjustLogView(QuotaAdjustLog log) {
        this.id = log.getId();
        this.userId = log.getUserId();
        this.operatorId = log.getOperatorId();
        this.delta = log.getDelta();
        this.beforeQuota = log.getBeforeQuota();
        this.afterQuota = log.getAfterQuota();
        this.reason = log.getReason();
        this.createdAt = log.getCreatedAt();
    }

    public void setUserPhone(String userPhone) { this.userPhone = userPhone; }
    public void setUserNickname(String userNickname) { this.userNickname = userNickname; }
    public void setOperatorPhone(String operatorPhone) { this.operatorPhone = operatorPhone; }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public Long getOperatorId() { return operatorId; }
    public int getDelta() { return delta; }
    public int getBeforeQuota() { return beforeQuota; }
    public int getAfterQuota() { return afterQuota; }
    public String getReason() { return reason; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public String getUserPhone() { return userPhone; }
    public String getUserNickname() { return userNickname; }
    public String getOperatorPhone() { return operatorPhone; }
}
