package com.yunxi.one.invitation.dto;

public class InvitationSummaryView {

    private final String inviteCode;
    private final String inviteLink;
    private final int invitedCount;
    private final boolean bound;
    private final String boundInviterName;
    private final String inviteBindHint;
    private final boolean inviteExpired;
    private final boolean membershipRewardEnabled;
    private final int membershipRewardThreshold;
    private final int membershipRewardDays;

    public InvitationSummaryView(String inviteCode, String inviteLink, int invitedCount,
                                 boolean bound, String boundInviterName, String inviteBindHint,
                                 boolean inviteExpired, boolean membershipRewardEnabled, int membershipRewardThreshold,
                                 int membershipRewardDays) {
        this.inviteCode = inviteCode;
        this.inviteLink = inviteLink;
        this.invitedCount = invitedCount;
        this.bound = bound;
        this.boundInviterName = boundInviterName;
        this.inviteBindHint = inviteBindHint;
        this.inviteExpired = inviteExpired;
        this.membershipRewardEnabled = membershipRewardEnabled;
        this.membershipRewardThreshold = membershipRewardThreshold;
        this.membershipRewardDays = membershipRewardDays;
    }

    public String getInviteCode() {
        return inviteCode;
    }

    public String getInviteLink() {
        return inviteLink;
    }

    public int getInvitedCount() {
        return invitedCount;
    }

    public boolean isBound() {
        return bound;
    }

    public String getBoundInviterName() {
        return boundInviterName;
    }

    public String getInviteBindHint() {
        return inviteBindHint;
    }

    public boolean isInviteExpired() {
        return inviteExpired;
    }

    public boolean isMembershipRewardEnabled() {
        return membershipRewardEnabled;
    }

    public int getMembershipRewardThreshold() {
        return membershipRewardThreshold;
    }

    public int getMembershipRewardDays() {
        return membershipRewardDays;
    }
}
