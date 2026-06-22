package com.yunxi.one.quota.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class UpdateAdminUserRequest {

    @NotBlank(message = "手机号不能为空")
    @Size(max = 30, message = "手机号长度不能超过30个字符")
    private String phone;

    @Size(max = 100, message = "昵称长度不能超过100个字符")
    private String nickname;

    @Min(value = 0, message = "状态不正确")
    @Max(value = 1, message = "状态不正确")
    private int status = 1;

    private Boolean membershipEnabled;

    private Long membershipPlanId;

    private String membershipExpireAt;

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public Boolean getMembershipEnabled() {
        return membershipEnabled;
    }

    public void setMembershipEnabled(Boolean membershipEnabled) {
        this.membershipEnabled = membershipEnabled;
    }

    public Long getMembershipPlanId() {
        return membershipPlanId;
    }

    public void setMembershipPlanId(Long membershipPlanId) {
        this.membershipPlanId = membershipPlanId;
    }

    public String getMembershipExpireAt() {
        return membershipExpireAt;
    }

    public void setMembershipExpireAt(String membershipExpireAt) {
        this.membershipExpireAt = membershipExpireAt;
    }
}
