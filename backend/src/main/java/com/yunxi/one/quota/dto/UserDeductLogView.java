package com.yunxi.one.quota.dto;

import java.time.OffsetDateTime;

/**
 * 用户端扣减日志视图，不暴露内部标识符
 */
public class UserDeductLogView {

    private final int deductCount;
    private final Integer beforeQuota;
    private final Integer afterQuota;
    private final String status;
    private final String failReason;
    private final OffsetDateTime createdAt;

    public UserDeductLogView(QuotaDeductLogView v) {
        this.deductCount = v.getDeductCount();
        this.beforeQuota = v.getBeforeQuota();
        this.afterQuota = v.getAfterQuota();
        this.status = v.getStatus();
        this.failReason = v.getFailReason();
        this.createdAt = v.getCreatedAt();
    }

    public int getDeductCount() { return deductCount; }
    public Integer getBeforeQuota() { return beforeQuota; }
    public Integer getAfterQuota() { return afterQuota; }
    public String getStatus() { return status; }
    public String getFailReason() { return failReason; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
