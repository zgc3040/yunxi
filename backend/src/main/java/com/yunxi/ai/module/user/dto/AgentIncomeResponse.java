package com.yunxi.ai.module.user.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class AgentIncomeResponse {

    private BigDecimal totalIncome = BigDecimal.ZERO;
    private BigDecimal withdrawableIncome = BigDecimal.ZERO;
    private BigDecimal withdrawnIncome = BigDecimal.ZERO;
    private List<AgentIncomeRecordResponse> records = new ArrayList<AgentIncomeRecordResponse>();

    public BigDecimal getTotalIncome() {
        return totalIncome;
    }

    public void setTotalIncome(BigDecimal totalIncome) {
        this.totalIncome = totalIncome;
    }

    public BigDecimal getWithdrawableIncome() {
        return withdrawableIncome;
    }

    public void setWithdrawableIncome(BigDecimal withdrawableIncome) {
        this.withdrawableIncome = withdrawableIncome;
    }

    public BigDecimal getWithdrawnIncome() {
        return withdrawnIncome;
    }

    public void setWithdrawnIncome(BigDecimal withdrawnIncome) {
        this.withdrawnIncome = withdrawnIncome;
    }

    public List<AgentIncomeRecordResponse> getRecords() {
        return records;
    }

    public void setRecords(List<AgentIncomeRecordResponse> records) {
        this.records = records;
    }
}
