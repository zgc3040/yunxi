package com.yunxi.one.auth.domain;

public class UserQuota {

    private final Long userId;
    private final int totalQuota;
    private final int usedQuota;
    private final int remainingQuota;
    private final int membershipRemainingQuota;

    public UserQuota(Long userId, int totalQuota, int usedQuota, int remainingQuota) {
        this(userId, totalQuota, usedQuota, remainingQuota, 0);
    }

    public UserQuota(Long userId, int totalQuota, int usedQuota, int remainingQuota, int membershipRemainingQuota) {
        this.userId = userId;
        this.totalQuota = totalQuota;
        this.usedQuota = usedQuota;
        this.remainingQuota = remainingQuota;
        this.membershipRemainingQuota = membershipRemainingQuota;
    }

    public Long getUserId() {
        return userId;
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

    public int getMembershipRemainingQuota() {
        return membershipRemainingQuota;
    }
}
