package com.yunxi.one.admin.plan;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class PlanView {
    private final Long id;
    private final String planType;
    private final String planName;
    private final String description;
    private final BigDecimal price;
    private final BigDecimal originalPrice;
    private final Integer validityDays;
    private final Long quotaTokens;
    private final String leftLabel;
    private final String rightLabel;
    private final Integer sortOrder;
    private final Boolean enabled;
    private final String allowedFeatures;
    private final Integer contextTurns;
    private final OffsetDateTime updateTime;

    public PlanView(Long id, String planType, String planName, String description, BigDecimal price,
                    BigDecimal originalPrice, Integer validityDays, Long quotaTokens, String leftLabel,
                    String rightLabel, Integer sortOrder, Boolean enabled, String allowedFeatures,
                    Integer contextTurns, OffsetDateTime updateTime) {
        this.id = id;
        this.planType = planType;
        this.planName = planName;
        this.description = description;
        this.price = price;
        this.originalPrice = originalPrice;
        this.validityDays = validityDays;
        this.quotaTokens = quotaTokens;
        this.leftLabel = leftLabel;
        this.rightLabel = rightLabel;
        this.sortOrder = sortOrder;
        this.enabled = enabled;
        this.allowedFeatures = allowedFeatures;
        this.contextTurns = contextTurns;
        this.updateTime = updateTime;
    }

    public Long getId() { return id; }
    public String getPlanType() { return planType; }
    public String getPlanName() { return planName; }
    public String getDescription() { return description; }
    public BigDecimal getPrice() { return price; }
    public BigDecimal getOriginalPrice() { return originalPrice; }
    public Integer getValidityDays() { return validityDays; }
    public Long getQuotaTokens() { return quotaTokens; }
    public String getLeftLabel() { return leftLabel; }
    public String getRightLabel() { return rightLabel; }
    public Integer getSortOrder() { return sortOrder; }
    public Boolean getEnabled() { return enabled; }
    public String getAllowedFeatures() { return allowedFeatures; }
    public Integer getContextTurns() { return contextTurns; }
    public OffsetDateTime getUpdateTime() { return updateTime; }
}
