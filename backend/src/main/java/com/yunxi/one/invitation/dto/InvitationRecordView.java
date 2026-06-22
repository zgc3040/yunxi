package com.yunxi.one.invitation.dto;

import com.yunxi.one.auth.domain.UserAccount;
import com.yunxi.one.invitation.domain.InvitationRecord;

import java.time.OffsetDateTime;

public class InvitationRecordView {

    private final Long id;
    private final String inviteeNickname;
    private final String inviteePhoneMask;
    private final int rewardQuota;
    private final OffsetDateTime createdAt;

    public InvitationRecordView(InvitationRecord record, UserAccount invitee) {
        this.id = record.getId();
        this.inviteeNickname = invitee == null ? "用户" : invitee.getNickname();
        this.inviteePhoneMask = maskPhone(invitee == null ? null : invitee.getPhone());
        this.rewardQuota = record.getInviterRewardQuota();
        this.createdAt = record.getCreatedAt();
    }

    public Long getId() {
        return id;
    }

    public String getInviteeNickname() {
        return inviteeNickname;
    }

    public String getInviteePhoneMask() {
        return inviteePhoneMask;
    }

    public int getRewardQuota() {
        return rewardQuota;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    private static String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return "";
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
}
