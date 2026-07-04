package com.yunxi.ai.module.admin.dto;

import java.math.BigDecimal;

public class AdminAgentRewardRule {
    private String id;
    private Integer enabled;
    private Integer customerThreshold;
    private BigDecimal developerIncomeThreshold;
    private BigDecimal rewardAmount;
    private String displayName;
    private String remark;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }
    public Integer getCustomerThreshold() { return customerThreshold; }
    public void setCustomerThreshold(Integer customerThreshold) { this.customerThreshold = customerThreshold; }
    public BigDecimal getDeveloperIncomeThreshold() { return developerIncomeThreshold; }
    public void setDeveloperIncomeThreshold(BigDecimal developerIncomeThreshold) { this.developerIncomeThreshold = developerIncomeThreshold; }
    public BigDecimal getRewardAmount() { return rewardAmount; }
    public void setRewardAmount(BigDecimal rewardAmount) { this.rewardAmount = rewardAmount; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
