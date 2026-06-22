package com.yunxi.one.auth.dto;

import com.yunxi.one.auth.domain.UserQuota;

import java.time.OffsetDateTime;

public class QuotaView {

    private final int totalQuota;
    private final int usedQuota;
    private final int remainingQuota;
    private final int remainingPercent;
    private final String membershipStatus;
    private final OffsetDateTime membershipExpireAt;

    public QuotaView(int totalQuota, int usedQuota, int remainingQuota, int remainingPercent,
                     String membershipStatus, OffsetDateTime membershipExpireAt) {
        this.totalQuota = totalQuota;
        this.usedQuota = usedQuota;
        this.remainingQuota = remainingQuota;
        this.remainingPercent = remainingPercent;
        this.membershipStatus = membershipStatus;
        this.membershipExpireAt = membershipExpireAt;
    }

    public static QuotaView from(UserQuota quota) {
        return from(quota, "非会员", null);
    }

    public static QuotaView from(UserQuota quota, String membershipStatus, OffsetDateTime membershipExpireAt) {
        int percent = quota.getTotalQuota() <= 0
                ? 0
                : Math.max(0, Math.min(100, quota.getRemainingQuota() * 100 / quota.getTotalQuota()));
        return new QuotaView(quota.getTotalQuota(), quota.getUsedQuota(), quota.getRemainingQuota(), percent,
                membershipStatus == null ? "非会员" : membershipStatus, membershipExpireAt);
    }

    public int getTotalQuota() {
        return totalQuota;
    }

    public int getUsedQuota() {
        return usedQuota;
    }

    public int getRemainingQuota() {
        return remainingQuota;
    }

    public int getRemainingPercent() {
        return remainingPercent;
    }

    public String getMembershipStatus() {
        return membershipStatus;
    }

    public OffsetDateTime getMembershipExpireAt() {
        return membershipExpireAt;
    }
}
