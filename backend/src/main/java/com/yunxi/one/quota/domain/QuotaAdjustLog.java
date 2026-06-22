package com.yunxi.one.quota.domain;

import java.time.OffsetDateTime;

public class QuotaAdjustLog {

    private final Long id;
    private final Long userId;
    private final Long operatorId;
    private final int delta;
    private final int beforeQuota;
    private final int afterQuota;
    private final String reason;
    private final OffsetDateTime createdAt;

    public QuotaAdjustLog(Long id, Long userId, Long operatorId, int delta, int beforeQuota, int afterQuota,
                          String reason, OffsetDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.operatorId = operatorId;
        this.delta = delta;
        this.beforeQuota = beforeQuota;
        this.afterQuota = afterQuota;
        this.reason = reason;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getOperatorId() {
        return operatorId;
    }

    public int getDelta() {
        return delta;
    }

    public int getBeforeQuota() {
        return beforeQuota;
    }

    public int getAfterQuota() {
        return afterQuota;
    }

    public String getReason() {
        return reason;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}
