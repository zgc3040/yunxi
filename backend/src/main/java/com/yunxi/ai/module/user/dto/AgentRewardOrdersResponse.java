package com.yunxi.ai.module.user.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class AgentRewardOrdersResponse {
    private Integer totalOrders;
    private BigDecimal totalOrderAmount;
    private BigDecimal totalRewardAmount;
    private List<AgentIncomeRecordResponse> records = new ArrayList<AgentIncomeRecordResponse>();

    public Integer getTotalOrders() {
        return totalOrders;
    }

    public void setTotalOrders(Integer totalOrders) {
        this.totalOrders = totalOrders;
    }

    public BigDecimal getTotalOrderAmount() {
        return totalOrderAmount;
    }

    public void setTotalOrderAmount(BigDecimal totalOrderAmount) {
        this.totalOrderAmount = totalOrderAmount;
    }

    public BigDecimal getTotalRewardAmount() {
        return totalRewardAmount;
    }

    public void setTotalRewardAmount(BigDecimal totalRewardAmount) {
        this.totalRewardAmount = totalRewardAmount;
    }

    public List<AgentIncomeRecordResponse> getRecords() {
        return records;
    }

    public void setRecords(List<AgentIncomeRecordResponse> records) {
        this.records = records;
    }
}
