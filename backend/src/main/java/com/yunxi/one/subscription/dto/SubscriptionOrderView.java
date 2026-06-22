package com.yunxi.one.subscription.dto;

import com.yunxi.one.auth.dto.QuotaView;
import com.yunxi.one.subscription.domain.UserOrder;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class SubscriptionOrderView {

    private final Long id;
    private final String packageType;
    private final BigDecimal amount;
    private final Integer quotaAmount;
    private final String payStatus;
    private final String orderNo;
    private final String payMethod;
    private final String transactionId;
    private final OffsetDateTime payTime;
    private final OffsetDateTime createdAt;
    private final QuotaView quota;

    public SubscriptionOrderView(UserOrder order, QuotaView quota) {
        this.id = order.getId();
        this.packageType = order.getPackageType();
        this.amount = order.getAmount();
        this.quotaAmount = order.getQuotaAmount();
        this.payStatus = order.getPayStatus();
        this.orderNo = order.getOrderNo();
        this.payMethod = order.getPayMethod();
        this.transactionId = order.getTransactionId();
        this.payTime = order.getPayTime();
        this.createdAt = order.getCreatedAt();
        this.quota = quota;
    }

    public Long getId() {
        return id;
    }

    public String getPackageType() {
        return packageType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public Integer getQuotaAmount() {
        return quotaAmount;
    }

    public String getPayStatus() {
        return payStatus;
    }

    public String getOrderNo() { return orderNo; }
    public String getPayMethod() { return payMethod; }
    public String getTransactionId() { return transactionId; }
    public OffsetDateTime getPayTime() { return payTime; }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public QuotaView getQuota() {
        return quota;
    }
}
