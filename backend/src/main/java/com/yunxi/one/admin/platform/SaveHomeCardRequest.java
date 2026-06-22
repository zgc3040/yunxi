package com.yunxi.one.admin.platform;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SaveHomeCardRequest {
    private int sortOrder;

    @Size(max = 20)
    private String cardType = "feature";

    @NotBlank
    @Size(max = 120)
    private String title;

    @NotBlank
    @Size(max = 500)
    private String description;

    private Boolean enabled;

    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public String getCardType() { return cardType; }
    public void setCardType(String cardType) { this.cardType = cardType; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Boolean getEnabled() { return enabled; }
    public void setEnabled(Boolean enabled) { this.enabled = enabled; }
}