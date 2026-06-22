package com.yunxi.one.quota.dto;

import com.yunxi.one.auth.domain.UserAccount;
import com.yunxi.one.auth.domain.UserQuota;

import java.time.OffsetDateTime;

public class AdminUserQuotaView {

    private final Long userId;
    private final String phone;
    private final String nickname;
    private final String role;
    private final int status;
    private final int totalQuota;
    private final int usedQuota;
    private final int remainingQuota;
    private final int remainingPercent;
    private final String membershipStatus;
    private final Long membershipPlanId;
    private final OffsetDateTime membershipExpireAt;
    private final OffsetDateTime lastLoginAt;
    private final OffsetDateTime createdAt;

    public AdminUserQuotaView(UserAccount user, UserQuota quota) {
        this(user, quota, "非会员", null, null, false);
    }

    public AdminUserQuotaView(UserAccount user, UserQuota quota, String membershipStatus,
                              OffsetDateTime membershipExpireAt) {
        this(user, quota, membershipStatus, membershipExpireAt, null, false);
    }

    public AdminUserQuotaView(UserAccount user, UserQuota quota, String membershipStatus,
                              OffsetDateTime membershipExpireAt, Long membershipPlanId) {
        this(user, quota, membershipStatus, membershipExpireAt, membershipPlanId, false);
    }

    public AdminUserQuotaView(UserAccount user, UserQuota quota, String membershipStatus,
                              OffsetDateTime membershipExpireAt, boolean maskPhone) {
        this(user, quota, membershipStatus, membershipExpireAt, null, maskPhone);
    }

    public AdminUserQuotaView(UserAccount user, UserQuota quota, String membershipStatus,
                              OffsetDateTime membershipExpireAt, Long membershipPlanId, boolean maskPhone) {
        this.userId = user.getId();
        this.phone = maskPhone ? maskPhone(user.getPhone()) : user.getPhone();
        this.nickname = user.getNickname();
        this.role = user.getRole().name();
        this.status = user.getStatus();
        this.totalQuota = quota.getTotalQuota();
        this.usedQuota = quota.getUsedQuota();
        this.remainingQuota = quota.getRemainingQuota();
        this.remainingPercent = quota.getTotalQuota() <= 0
                ? 0
                : Math.max(0, Math.min(100, quota.getRemainingQuota() * 100 / quota.getTotalQuota()));
        this.membershipStatus = membershipStatus;
        this.membershipPlanId = membershipPlanId;
        this.membershipExpireAt = membershipExpireAt;
        this.lastLoginAt = user.getLastLoginAt();
        this.createdAt = user.getCreatedAt();
    }

    private static String maskPhone(String value) {
        if (value == null || value.length() < 7) {
            return "";
        }
        return value.substring(0, 3) + "****" + value.substring(value.length() - 4);
    }

    public Long getUserId() {
        return userId;
    }

    public String getPhone() {
        return phone;
    }

    public String getNickname() {
        return nickname;
    }

    public String getRole() {
        return role;
    }

    public int getStatus() {
        return status;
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

    public Long getMembershipPlanId() {
        return membershipPlanId;
    }

    public OffsetDateTime getMembershipExpireAt() {
        return membershipExpireAt;
    }

    public OffsetDateTime getLastLoginAt() {
        return lastLoginAt;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}
