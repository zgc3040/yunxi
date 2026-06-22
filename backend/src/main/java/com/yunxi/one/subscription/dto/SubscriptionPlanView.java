package com.yunxi.one.subscription.dto;

import com.yunxi.one.subscription.domain.SubscriptionPlan;

import java.math.BigDecimal;

public class SubscriptionPlanView {

    private final String code;
    private final String name;
    private final String description;
    private final BigDecimal amount;
    private final int tokenQuota;
    private final int validityDays;
    private final String badge;
    private final boolean recommended;
    private final String allowedFeatures;
    private final String billingPeriod;

    public SubscriptionPlanView(SubscriptionPlan plan) {
        this.code = plan.getCode();
        this.name = plan.getName();
        this.description = plan.getDescription();
        this.amount = plan.getAmount();
        this.tokenQuota = plan.getTokenQuota();
        this.validityDays = plan.getValidityDays();
        this.badge = plan.getBadge();
        this.recommended = plan.isRecommended();
        this.allowedFeatures = plan.getAllowedFeatures();
        this.billingPeriod = plan.getBillingPeriod();
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public int getTokenQuota() {
        return tokenQuota;
    }

    public int getValidityDays() {
        return validityDays;
    }

    public String getBadge() {
        return badge;
    }

    public boolean isRecommended() {
        return recommended;
    }

    public String getAllowedFeatures() {
        return allowedFeatures;
    }

    public String getBillingPeriod() {
        return billingPeriod;
    }
}
