package com.yunxi.one.subscription.dto;

import jakarta.validation.constraints.NotBlank;

public class CreateSubscriptionOrderRequest {

    @NotBlank(message = "套餐不能为空")
    private String planCode;
    private String paymentMethod;

    public String getPlanCode() {
        return planCode;
    }

    public void setPlanCode(String planCode) {
        this.planCode = planCode;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }
}
