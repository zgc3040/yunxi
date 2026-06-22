package com.yunxi.one.admin;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class AdminOrderView {
    private final Long id;
    private final Long userId;
    private final String phone;
    private final String packageType;
    private final BigDecimal amount;
    private final Long quotaAmount;
    private final String payStatus;
    private final String orderNo;
    private final String payMethod;
    private final String transactionId;
    private final OffsetDateTime createTime;
    private final OffsetDateTime payTime;

    AdminOrderView(Long id, Long userId, String phone, String packageType, BigDecimal amount,
                   Long quotaAmount, String payStatus, String orderNo, String payMethod,
                   String transactionId, OffsetDateTime createTime, OffsetDateTime payTime) {
        this.id = id;
        this.userId = userId;
        this.phone = phone;
        this.packageType = packageType;
        this.amount = amount;
        this.quotaAmount = quotaAmount;
        this.payStatus = payStatus;
        this.orderNo = orderNo;
        this.payMethod = payMethod;
        this.transactionId = transactionId;
        this.createTime = createTime;
        this.payTime = payTime;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public String getPhone() {
        return phone;
    }

    public String getPackageType() {
        return packageType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public Long getQuotaAmount() {
        return quotaAmount;
    }

    public String getPayStatus() {
        return payStatus;
    }

    public String getOrderNo() {
        return orderNo;
    }

    public String getPayMethod() {
        return payMethod;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public OffsetDateTime getCreateTime() {
        return createTime;
    }

    public OffsetDateTime getPayTime() {
        return payTime;
    }
}
