package com.yunxi.ai.module.user.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class AgentCustomersResponse {
    private Integer totalCustomers;
    private Integer paidCustomers;
    private BigDecimal totalOrderAmount;
    private BigDecimal totalCommissionAmount;
    private List<AgentFanRecordResponse> records = new ArrayList<AgentFanRecordResponse>();

    public Integer getTotalCustomers() {
        return totalCustomers;
    }

    public void setTotalCustomers(Integer totalCustomers) {
        this.totalCustomers = totalCustomers;
    }

    public Integer getPaidCustomers() {
        return paidCustomers;
    }

    public void setPaidCustomers(Integer paidCustomers) {
        this.paidCustomers = paidCustomers;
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
