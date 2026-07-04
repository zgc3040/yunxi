package com.yunxi.ai.module.admin.dto;

import java.math.BigDecimal;

public class AdminAgentResponse {
    private Long id;
    private String username;
    private String nickname;
    private String mobile;
    private String email;
    private Long agentPackageId;
    private String agentLevel;
    private String agentExpireTime;
    private Integer totalCustomers;
    private BigDecimal totalIncome;
    private BigDecimal developerIncome;
    private BigDecimal withdrawnIncome;
    private String createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public String getMobile() { return mobile; }
    public void setMobile(String mobile) { this.mobile = mobile; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public Long getAgentPackageId() { return agentPackageId; }
    public void setAgentPackageId(Long agentPackageId) { this.agentPackageId = agentPackageId; }
    public String getAgentLevel() { return agentLevel; }
    public void setAgentLevel(String agentLevel) { this.agentLevel = agentLevel; }
    public String getAgentExpireTime() { return agentExpireTime; }
    public void setAgentExpireTime(String agentExpireTime) { this.agentExpireTime = agentExpireTime; }
    public Integer getTotalCustomers() { return totalCustomers; }
    public void setTotalCustomers(Integer totalCustomers) { this.totalCustomers = totalCustomers; }
    public BigDecimal getTotalIncome() { return totalIncome; }
    public void setTotalIncome(BigDecimal totalIncome) { this.totalIncome = totalIncome; }
    public BigDecimal getDeveloperIncome() { return developerIncome; }
    public void setDeveloperIncome(BigDecimal developerIncome) { this.developerIncome = developerIncome; }
    public BigDecimal getWithdrawnIncome() { return withdrawnIncome; }
    public void setWithdrawnIncome(BigDecimal withdrawnIncome) { this.withdrawnIncome = withdrawnIncome; }
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}
