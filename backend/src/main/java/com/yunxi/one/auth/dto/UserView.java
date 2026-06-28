package com.yunxi.one.auth.dto;

import com.yunxi.one.auth.domain.UserAccount;

import java.time.OffsetDateTime;

public class UserView {

    private final Long id;
    private final String phone;
    private final String username;
    private final String nickname;
    private final String displayName;
    private final String role;
    private final boolean youthMode;
    private final boolean stickerEnabled;
    private final String membershipStatus;
    private final OffsetDateTime createdAt;

    public UserView(Long id, String phone, String username, String nickname, String role,
                    OffsetDateTime createdAt) {
        this(id, phone, username, nickname, role, false, true, "非会员", createdAt);
    }

    public UserView(Long id, String phone, String username, String nickname, String role,
                    String membershipStatus, OffsetDateTime createdAt) {
        this(id, phone, username, nickname, role, false, true, membershipStatus, createdAt);
    }

    public UserView(Long id, String phone, String username, String nickname, String role,
                    boolean youthMode, boolean stickerEnabled, String membershipStatus, OffsetDateTime createdAt) {
        this.id = id;
        this.phone = phone;
        this.username = username;
        this.nickname = nickname;
        this.displayName = resolveDisplayName(phone, nickname);
        this.role = role;
        this.youthMode = youthMode;
        this.stickerEnabled = stickerEnabled;
        this.membershipStatus = cleanMembershipStatus(membershipStatus);
        this.createdAt = createdAt;
    }

    public static UserView from(UserAccount user) {
        return from(user, "非会员");
    }

    public static UserView from(UserAccount user, String membershipStatus) {
        return new UserView(user.getId(), user.getPhone(), user.getUsername(), user.getNickname(),
                user.getRole().name(), user.isYouthMode(), user.isStickerEnabled(), membershipStatus, user.getCreatedAt());
    }

    public Long getId() {
        return id;
    }

    public String getPhone() {
        return maskPhone(phone);
    }

    public String getRawPhone() {
        return phone;
    }

    public String getUsername() {
        return username;
    }

    public String getNickname() {
        return nickname;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getRole() {
        return role;
    }

    public boolean isYouthMode() {
        return youthMode;
    }

    public boolean isStickerEnabled() {
        return stickerEnabled;
    }

    public String getMembershipStatus() {
        return membershipStatus;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    private static String resolveDisplayName(String phone, String nickname) {
        if (nickname != null && !nickname.isBlank()) {
            return nickname.trim();
        }
        if (phone != null && phone.length() >= 4) {
            return "用户" + phone.substring(phone.length() - 4);
        }
        return "用户";
    }

    private static String cleanMembershipStatus(String membershipStatus) {
        return membershipStatus == null || membershipStatus.isBlank() ? "非会员" : membershipStatus.trim();
    }

    private static String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) return phone;
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
}
