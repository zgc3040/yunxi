package com.yunxi.one.subscription.dto;

public class MonthlyRefreshInfoView {

    private final boolean enabled;
    private final int refreshAmount;

    public MonthlyRefreshInfoView(boolean enabled, int refreshAmount) {
        this.enabled = enabled;
        this.refreshAmount = refreshAmount;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public int getRefreshAmount() {
        return refreshAmount;
    }
}
