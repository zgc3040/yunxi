package com.yunxi.one.invitation.domain;

import java.time.OffsetDateTime;

public class InvitationRecord {

    private final Long id;
    private final Long inviterUserId;
    private final Long inviteeUserId;
    private final int inviterRewardQuota;
    private final int inviteeRewardQuota;
    private final OffsetDateTime createdAt;

    public InvitationRecord(Long id, Long inviterUserId, Long inviteeUserId, int inviterRewardQuota,
                            int inviteeRewardQuota, OffsetDateTime createdAt) {
        this.id = id;
        this.inviterUserId = inviterUserId;
        this.inviteeUserId = inviteeUserId;
        this.inviterRewardQuota = inviterRewardQuota;
        this.inviteeRewardQuota = inviteeRewardQuota;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Long getInviterUserId() {
        return inviterUserId;
    }

    public Long getInviteeUserId() {
        return inviteeUserId;
    }

    public int getInviterRewardQuota() {
        return inviterRewardQuota;
    }

    public int getInviteeRewardQuota() {
        return inviteeRewardQuota;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}
