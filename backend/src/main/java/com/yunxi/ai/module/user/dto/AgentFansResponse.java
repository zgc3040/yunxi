package com.yunxi.ai.module.user.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class AgentFansResponse {
    private Integer totalFans;
    private Integer paidFans;
    private BigDecimal totalOrderAmount;
    private BigDecimal totalCommissionAmount;
    private List<AgentFanRecordResponse> records = new ArrayList<AgentFanRecordResponse>();

    public Integer getTotalFans() {
        return totalFans;
    }

    public void setTotalFans(Integer totalFans) {
        this.totalFans = totalFans;
    }

    public Integer getPaidFans() {
        return paidFans;
    }

    public void setPaidFans(Integer paidFans) {
        this.paidFans = paidFans;
    }

    public BigDecimal getTotalOrderAmount() {
        return totalOrderAmount;
    }

    public void setTotalOrderAmount(BigDecimal totalOrderAmount) {
        this.totalOrderAmount = totalOrderAmount;
    }

    public BigDecimal getTotalCommissionAmount() {
        return totalCommissionAmount;
    }

    public void setTotalCommissionAmount(BigDecimal totalCommissionAmount) {
        this.totalCommissionAmount = totalCommissionAmount;
    }

    public List<AgentFanRecordResponse> getRecords() {
        return records;
    }

    public void setRecords(List<AgentFanRecordResponse> records) {
        this.records = records;
    }
}
