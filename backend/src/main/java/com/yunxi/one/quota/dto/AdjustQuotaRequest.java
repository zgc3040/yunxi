package com.yunxi.one.quota.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public class AdjustQuotaRequest {

    @Min(-100000000)
    @Max(100000000)
    private int delta;

    @Size(max = 500)
    private String reason;

    public int getDelta() {
        return delta;
    }

    public void setDelta(int delta) {
        this.delta = delta;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
