package com.yunxi.ai.module.payment.dto;

public class PaymentConfigResponse {
    private Integer wechatH5Enabled;
    private Integer alipayH5Enabled;

    public Integer getWechatH5Enabled() {
        return wechatH5Enabled;
    }

    public void setWechatH5Enabled(Integer wechatH5Enabled) {
        this.wechatH5Enabled = wechatH5Enabled;
    }

    public Integer getAlipayH5Enabled() {
        return alipayH5Enabled;
    }

    public void setAlipayH5Enabled(Integer alipayH5Enabled) {
        this.alipayH5Enabled = alipayH5Enabled;
    }
}
