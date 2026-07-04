package com.yunxi.ai.module.user.dto;

import java.math.BigDecimal;
import java.util.List;

public class WithdrawalSummaryResponse {

    private BigDecimal withdrawableIncome;
    private String alipayRealName;
    private String alipayAccount;
    private List<WithdrawalOrderResponse> records;

    public BigDecimal getWithdrawableIncome() {
        return withdrawableIncome;
    }

    public void setWithdrawableIncome(BigDecimal withdrawableIncome) {
        this.withdrawableIncome = withdrawableIncome;
    }

    public String getAlipayRealName() {
        return alipayRealName;
    }

    public void setAlipayRealName(String alipayRealName) {
        this.alipayRealName = alipayRealName;
    }

    public String getAlipayAccount() {
        return alipayAccount;
    }

    public void setAlipayAccount(String alipayAccount) {
        this.alipayAccount = alipayAccount;
    }

    public List<WithdrawalOrderResponse> getRecords() {
        return records;
    }

    public void setRecords(List<WithdrawalOrderResponse> records) {
        this.records = records;
    }
}
