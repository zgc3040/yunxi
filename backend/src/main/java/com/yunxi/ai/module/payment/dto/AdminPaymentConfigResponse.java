package com.yunxi.ai.module.payment.dto;

public class AdminPaymentConfigResponse {
    private Integer wechatH5Enabled;
    private String wechatAppId;
    private String wechatMchId;
    private String wechatNotifyUrl;
    private String wechatPrivateKeyPath;
    private String wechatApiV3Key;
    private Integer alipayH5Enabled;
    private String alipayAppId;
    private String alipayGatewayUrl;
    private String alipayNotifyUrl;
    private String alipayPrivateKey;
    private String alipayPublicKey;

    public Integer getWechatH5Enabled() {
        return wechatH5Enabled;
    }

    public void setWechatH5Enabled(Integer wechatH5Enabled) {
        this.wechatH5Enabled = wechatH5Enabled;
    }

    public String getWechatAppId() {
        return wechatAppId;
    }

    public void setWechatAppId(String wechatAppId) {
        this.wechatAppId = wechatAppId;
    }

    public String getWechatMchId() {
        return wechatMchId;
    }

    public void setWechatMchId(String wechatMchId) {
        this.wechatMchId = wechatMchId;
    }

    public String getWechatNotifyUrl() {
        return wechatNotifyUrl;
    }

    public void setWechatNotifyUrl(String wechatNotifyUrl) {
        this.wechatNotifyUrl = wechatNotifyUrl;
    }

    public String getWechatPrivateKeyPath() {
        return wechatPrivateKeyPath;
    }

    public void setWechatPrivateKeyPath(String wechatPrivateKeyPath) {
        this.wechatPrivateKeyPath = wechatPrivateKeyPath;
    }

    public String getWechatApiV3Key() {
        return wechatApiV3Key;
    }

    public void setWechatApiV3Key(String wechatApiV3Key) {
        this.wechatApiV3Key = wechatApiV3Key;
    }

    public Integer getAlipayH5Enabled() {
        return alipayH5Enabled;
    }

    public void setAlipayH5Enabled(Integer alipayH5Enabled) {
        this.alipayH5Enabled = alipayH5Enabled;
    }

    public String getAlipayAppId() {
        return alipayAppId;
    }

    public void setAlipayAppId(String alipayAppId) {
        this.alipayAppId = alipayAppId;
    }

    public String getAlipayGatewayUrl() {
        return alipayGatewayUrl;
    }

    public void setAlipayGatewayUrl(String alipayGatewayUrl) {
        this.alipayGatewayUrl = alipayGatewayUrl;
    }

    public String getAlipayNotifyUrl() {
        return alipayNotifyUrl;
    }

    public void setAlipayNotifyUrl(String alipayNotifyUrl) {
        this.alipayNotifyUrl = alipayNotifyUrl;
    }

    public String getAlipayPrivateKey() {
        return alipayPrivateKey;
    }

    public void setAlipayPrivateKey(String alipayPrivateKey) {
        this.alipayPrivateKey = alipayPrivateKey;
    }

    public String getAlipayPublicKey() {
        return alipayPublicKey;
    }

    public void setAlipayPublicKey(String alipayPublicKey) {
        this.alipayPublicKey = alipayPublicKey;
    }
}
