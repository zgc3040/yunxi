package com.yunxi.one.subscription.domain;

import java.math.BigDecimal;

public class SubscriptionPlan {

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

    public SubscriptionPlan(String code, String name, String description, BigDecimal amount, int tokenQuota,
                            int validityDays, String badge, boolean recommended, String allowedFeatures,
                            String billingPeriod) {
        this.code = code;
        this.name = name;
        this.description = description;
        this.amount = amount;
        this.tokenQuota = tokenQuota;
        this.validityDays = validityDays;
        this.badge = badge;
        this.recommended = recommended;
        this.allowedFeatures = allowedFeatures;
        this.billingPeriod = billingPeriod;
    }

    public String getCode() { return code; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public BigDecimal getAmount() { return amount; }
    public int getTokenQuota() { return tokenQuota; }
    public int getValidityDays() { return validityDays; }
    public String getBadge() { return badge; }
    public boolean isRecommended() { return recommended; }
    public String getAllowedFeatures() { return allowedFeatures; }
    public String getBillingPeriod() { return billingPeriod; }
}
