package com.yunxi.ai.module.user.dto;

import java.math.BigDecimal;

public class WithdrawalCreateRequest {

    private BigDecimal amount;

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }
}
