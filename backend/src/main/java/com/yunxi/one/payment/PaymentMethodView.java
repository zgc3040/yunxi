package com.yunxi.one.payment;

public class PaymentMethodView {
    private final String code;
    private final String name;
    private final String iconUrl;
    private final boolean enabled;

    public PaymentMethodView(String code, String name, String iconUrl, boolean enabled) {
        this.code = code;
        this.name = name;
        this.iconUrl = iconUrl;
        this.enabled = enabled;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getIconUrl() {
        return iconUrl;
    }

    public boolean isEnabled() {
        return enabled;
    }
}
