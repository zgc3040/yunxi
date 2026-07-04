package com.yunxi.ai.module.admin.dto;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;

public class AdminUserSaveRequest {

    @NotBlank(message = "用户名不能为空")
    private String username;

    private String nickname;

    private String password;

    private String memberLevel = "FREE";

    private Long memberPackageId;

    private Integer isMember = 0;

    private String memberExpireTime;

    private String agentLevel;

    private Long agentPackageId;

    private Integer isAgent = 0;

    private String agentExpireTime;

    @Min(value = 0, message = "剩余次数不能小于0")
    private Integer remainGenerateCount = 0;

    @Min(value = 0, message = "状态值错误")
    @Max(value = 1, message = "状态值错误")
    private Integer status = 1;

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

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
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

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }
}
