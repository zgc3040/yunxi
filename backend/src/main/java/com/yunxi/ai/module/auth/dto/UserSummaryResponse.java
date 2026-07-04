package com.yunxi.ai.module.auth.dto;

import com.yunxi.ai.module.user.UserAccount;

public class UserSummaryResponse {

    private Long id;
    private String username;
    private String mobile;
    private String email;
    private String nickname;
    private String avatarUrl;
    private String memberLevel;
    private Integer isMember;
    private Integer isAgent;
    private String memberExpireTime;
    private Integer remainGenerateCount;
    private String createdAt;
    private String alipayRealName;
    private String alipayAccount;

    public static UserSummaryResponse from(UserAccount user) {
        UserSummaryResponse response = new UserSummaryResponse();
        response.setId(user.getId());
        response.setUsername(user.getUsername());
        response.setMobile(user.getMobile());
        response.setEmail(user.getEmail());
        response.setNickname(user.getNickname());
        response.setAvatarUrl(user.getAvatarUrl());
        response.setMemberLevel(user.getMemberLevel());
        response.setIsMember(user.getIsMember());
        response.setIsAgent(user.getIsAgent());
        response.setMemberExpireTime(user.getMemberExpireTime());
        response.setRemainGenerateCount(user.getRemainGenerateCount());
        response.setCreatedAt(user.getCreatedAt());
        response.setAlipayRealName(user.getAlipayRealName());
        response.setAlipayAccount(user.getAlipayAccount());
        return response;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getMobile() {
        return mobile;
    }

    public void setMobile(String mobile) {
        this.mobile = mobile;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    public String getMemberLevel() {
        return memberLevel;
    }

    public void setMemberLevel(String memberLevel) {
        this.memberLevel = memberLevel;
    }

    public Integer getIsMember() {
        return isMember;
    }

    public void setIsMember(Integer isMember) {
        this.isMember = isMember;
    }

    public Integer getIsAgent() {
        return isAgent;
    }

    public void setIsAgent(Integer isAgent) {
        this.isAgent = isAgent;
    }

    public String getMemberExpireTime() {
        return memberExpireTime;
    }

    public void setMemberExpireTime(String memberExpireTime) {
        this.memberExpireTime = memberExpireTime;
    }

    public Integer getRemainGenerateCount() {
        return remainGenerateCount;
    }

    public void setRemainGenerateCount(Integer remainGenerateCount) {
        this.remainGenerateCount = remainGenerateCount;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getAlipayRealName() {
        return alipayRealName;
    }

    public void setAlipayRealName(String alipayRealName) {
        this.alipayRealName = alipayRealName;
    }

    public String getAlipayAccount() {
        return alipayAccount;
    }

    public void setAlipayAccount(String alipayAccount) {
        this.alipayAccount = alipayAccount;
    }
}
