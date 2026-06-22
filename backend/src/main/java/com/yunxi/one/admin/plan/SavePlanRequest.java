package com.yunxi.one.admin.plan;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class SavePlanRequest {
    private String planType;

    @NotBlank
    private String planName;

    private String description;

    @NotNull
    @DecimalMin("0.00")
    private BigDecimal price;

    @DecimalMin("0.00")
    private BigDecimal originalPrice;

    @Min(0)
    private Integer validityDays = 30;

    @Min(0)
    private Long quotaTokens = 0L;

    private String leftLabel;
    private String rightLabel;
    private Integer sortOrder = 0;
    private Boolean enabled = true;
    private String allowedFeatures;
    @Min(1)
    @Max(200)
    private Integer contextTurns;

    public String getPlanType() { return planType; }
    public void setPlanType(String planType) { this.planType = planType; }
    public String getPlanName() { return planName; }
    public void setPlanName(String planName) { this.planName = planName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public BigDecimal getOriginalPrice() { return originalPrice; }
    public void setOriginalPrice(BigDecimal originalPrice) { this.originalPrice = originalPrice; }
    public Integer getValidityDays() { return validityDays; }
    public void setValidityDays(Integer validityDays) { this.validityDays = validityDays; }
    public Long getQuotaTokens() { return quotaTokens; }
    public void setQuotaTokens(Long quotaTokens) { this.quotaTokens = quotaTokens; }
    public String getLeftLabel() { return leftLabel; }
    public void setLeftLabel(String leftLabel) { this.leftLabel = leftLabel; }
    public String getRightLabel() { return rightLabel; }
    public void setRightLabel(String rightLabel) { this.rightLabel = rightLabel; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public Boolean getEnabled() { return enabled; }
    public void setEnabled(Boolean enabled) { this.enabled = enabled; }
    public String getAllowedFeatures() { return allowedFeatures; }
    public void setAllowedFeatures(String allowedFeatures) { this.allowedFeatures = allowedFeatures; }
    public Integer getContextTurns() { return contextTurns; }
    public void setContextTurns(Integer contextTurns) { this.contextTurns = contextTurns; }
}
