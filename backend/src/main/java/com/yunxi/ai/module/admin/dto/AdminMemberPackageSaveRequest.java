package com.yunxi.ai.module.admin.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

public class AdminMemberPackageSaveRequest {

    @NotBlank(message = "套餐名称不能为空")
    private String name;

    private String packageType = "MEMBER";
    private String description;

    @NotNull(message = "套餐价格不能为空")
    private BigDecimal price;

    private BigDecimal originalPrice;
    private Integer generateCount = 0;
    private Integer validDays = 30;
    private Integer giftMemberDays;
    private BigDecimal commissionRate;
    private String badgeText;
    private String rightBadgeText;
    private Integer sortOrder = 0;
    private Integer enabled = 1;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPackageType() {
        return packageType;
    }

    public void setPackageType(String packageType) {
        this.packageType = packageType;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public BigDecimal getOriginalPrice() {
        return originalPrice;
    }

    public void setOriginalPrice(BigDecimal originalPrice) {
        this.originalPrice = originalPrice;
    }

    public Integer getGenerateCount() {
        return generateCount;
    }

    public void setGenerateCount(Integer generateCount) {
        this.generateCount = generateCount;
    }

    public Integer getValidDays() {
        return validDays;
    }

    public void setValidDays(Integer validDays) {
        this.validDays = validDays;
    }

    public Integer getGiftMemberDays() {
        return giftMemberDays;
    }

    public void setGiftMemberDays(Integer giftMemberDays) {
        this.giftMemberDays = giftMemberDays;
    }

    public BigDecimal getCommissionRate() {
        return commissionRate;
    }

    public void setCommissionRate(BigDecimal commissionRate) {
        this.commissionRate = commissionRate;
    }

    public String getBadgeText() {
        return badgeText;
    }

    public void setBadgeText(String badgeText) {
        this.badgeText = badgeText;
    }

    public String getRightBadgeText() {
        return rightBadgeText;
    }

    public void setRightBadgeText(String rightBadgeText) {
        this.rightBadgeText = rightBadgeText;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    public Integer getEnabled() {
        return enabled;
    }

    public void setEnabled(Integer enabled) {
        this.enabled = enabled;
    }
}
