package com.yunxi.ai.module.admin.dto;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

public class AdminAgentRewardRequest {
    @NotNull(message = "奖励金额不能为空")
    @DecimalMin(value = "0.01", message = "奖励金额必须大于0")
    private BigDecimal amount;
    private String displayName;
    private String remark;
    private Integer allAgents;

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public Integer getAllAgents() {
        return allAgents;
    }

    public void setAllAgents(Integer allAgents) {
        this.allAgents = allAgents;
    }
}
