package com.yunxi.ai.module.user.dto;

import java.math.BigDecimal;

public class AgentCenterResponse {

    private Integer active;
    private String level;
    private String expireTime;
    private BigDecimal withdrawableIncome;
    private Integer totalCustomers;
    private BigDecimal totalWithdraw;
    private BigDecimal totalIncome;

    public Integer getActive() {
        return active;
    }

    public void setActive(Integer active) {
        this.active = active;
    }

    public String getLevel() {
        return level;
    }

    public void setLevel(String level) {
        this.level = level;
    }

    public String getExpireTime() {
        return expireTime;
    }

    public void setExpireTime(String expireTime) {
        this.expireTime = expireTime;
    }

    public BigDecimal getWithdrawableIncome() {
        return withdrawableIncome;
    }

    public void setWithdrawableIncome(BigDecimal withdrawableIncome) {
        this.withdrawableIncome = withdrawableIncome;
    }

    public Integer getTotalCustomers() {
        return totalCustomers;
    }

    public void setTotalCustomers(Integer totalCustomers) {
        this.totalCustomers = totalCustomers;
    }

    public BigDecimal getTotalWithdraw() {
        return totalWithdraw;
    }

    public void setTotalWithdraw(BigDecimal totalWithdraw) {
        this.totalWithdraw = totalWithdraw;
    }

    public BigDecimal getTotalIncome() {
        return totalIncome;
    }

    public void setTotalIncome(BigDecimal totalIncome) {
        this.totalIncome = totalIncome;
    }
}
