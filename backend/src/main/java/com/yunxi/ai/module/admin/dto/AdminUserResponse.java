package com.yunxi.ai.module.admin.dto;

import java.util.Date;

public class AdminUserResponse {

    private Long id;
    private String username;
    private String nickname;
    private String email;
    private String mobile;
    private String memberLevel;
    private Long memberPackageId;
    private Integer isMember;
    private String memberExpireTime;
    private String agentLevel;
    private Long agentPackageId;
    private Integer isAgent;
    private String agentExpireTime;
    private Integer remainGenerateCount;
    private Integer totalGenerateCount;
    private Integer status;
    private Date createdAt;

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

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMobile() {
        return mobile;
    }

    public void setMobile(String mobile) {
        this.mobile = mobile;
    }

    public String getMemberLevel() {
        return memberLevel;
    }

    public void setMemberLevel(String memberLevel) {
        this.memberLevel = memberLevel;
    }

    public Long getMemberPackageId() {
        return memberPackageId;
    }

    public void setMemberPackageId(Long memberPackageId) {
        this.memberPackageId = memberPackageId;
    }

    public Integer getIsMember() {
        return isMember;
    }

    public void setIsMember(Integer isMember) {
        this.isMember = isMember;
    }

    public String getMemberExpireTime() {
        return memberExpireTime;
    }

    public void setMemberExpireTime(String memberExpireTime) {
        this.memberExpireTime = memberExpireTime;
    }

    public String getAgentLevel() {
        return agentLevel;
    }

    public void setAgentLevel(String agentLevel) {
        this.agentLevel = agentLevel;
    }

    public Long getAgentPackageId() {
        return agentPackageId;
    }

    public void setAgentPackageId(Long agentPackageId) {
        this.agentPackageId = agentPackageId;
    }

    public Integer getIsAgent() {
        return isAgent;
    }

    public void setIsAgent(Integer isAgent) {
        this.isAgent = isAgent;
    }

    public String getAgentExpireTime() {
        return agentExpireTime;
    }

    public void setAgentExpireTime(String agentExpireTime) {
        this.agentExpireTime = agentExpireTime;
    }

    public Integer getRemainGenerateCount() {
        return remainGenerateCount;
    }

    public void setRemainGenerateCount(Integer remainGenerateCount) {
        this.remainGenerateCount = remainGenerateCount;
    }

    public Integer getTotalGenerateCount() {
        return totalGenerateCount;
    }

    public void setTotalGenerateCount(Integer totalGenerateCount) {
        this.totalGenerateCount = totalGenerateCount;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }
}
