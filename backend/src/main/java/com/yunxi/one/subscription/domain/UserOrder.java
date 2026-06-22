package com.yunxi.one.subscription.domain;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class UserOrder {

    private final Long id;
    private final Long userId;
    private final String packageType;
    private final BigDecimal amount;
    private final Integer quotaAmount;
    private final int validityDays;
    private final String payStatus;
    private final String orderNo;
    private final String payMethod;
    private final String transactionId;
    private final OffsetDateTime payTime;
    private final OffsetDateTime createdAt;

    public UserOrder(Long id, Long userId, String packageType, BigDecimal amount, Integer quotaAmount,
                     int validityDays,
                     String payStatus, String orderNo, String payMethod, String transactionId,
                     OffsetDateTime payTime, OffsetDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.packageType = packageType;
        this.amount = amount;
        this.quotaAmount = quotaAmount;
        this.validityDays = validityDays;
        this.payStatus = payStatus;
        this.orderNo = orderNo;
        this.payMethod = payMethod;
        this.transactionId = transactionId;
        this.payTime = payTime;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getPackageType() { return packageType; }
    public BigDecimal getAmount() { return amount; }
    public Integer getQuotaAmount() { return quotaAmount; }
    public int getValidityDays() { return validityDays; }
    public String getPayStatus() { return payStatus; }
    public String getOrderNo() { return orderNo; }
    public String getPayMethod() { return payMethod; }
    public String getTransactionId() { return transactionId; }
    public OffsetDateTime getPayTime() { return payTime; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
