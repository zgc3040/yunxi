package com.yunxi.ai.module.system.dto;

public class SmsConfigResponse {
    private Integer enabled;
    private String provider;
    private String endpoint;
    private String accessKeyId;
    private Boolean accessKeySecretConfigured;
    private String signName;
    private String templateCode;
    private String loginTemplateCode;
    private String changeMobileTemplateCode;
    private String resetPasswordTemplateCode;
    private String bindMobileTemplateCode;
    private String verifyMobileTemplateCode;
    private Integer codeExpireMinutes;

    public Integer getEnabled() {
        return enabled;
    }

    public void setEnabled(Integer enabled) {
        this.enabled = enabled;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getAccessKeyId() {
        return accessKeyId;
    }

    public void setAccessKeyId(String accessKeyId) {
        this.accessKeyId = accessKeyId;
    }

    public Boolean getAccessKeySecretConfigured() {
        return accessKeySecretConfigured;
    }

    public void setAccessKeySecretConfigured(Boolean accessKeySecretConfigured) {
        this.accessKeySecretConfigured = accessKeySecretConfigured;
    }

    public String getSignName() {
        return signName;
    }

    public void setSignName(String signName) {
        this.signName = signName;
    }

    public String getTemplateCode() {
        return templateCode;
    }

    public void setTemplateCode(String templateCode) {
        this.templateCode = templateCode;
    }

    public String getLoginTemplateCode() {
        return loginTemplateCode;
    }

    public void setLoginTemplateCode(String loginTemplateCode) {
        this.loginTemplateCode = loginTemplateCode;
    }

    public String getChangeMobileTemplateCode() {
        return changeMobileTemplateCode;
    }

    public void setChangeMobileTemplateCode(String changeMobileTemplateCode) {
        this.changeMobileTemplateCode = changeMobileTemplateCode;
    }

    public String getResetPasswordTemplateCode() {
        return resetPasswordTemplateCode;
    }

    public void setResetPasswordTemplateCode(String resetPasswordTemplateCode) {
        this.resetPasswordTemplateCode = resetPasswordTemplateCode;
    }

    public String getBindMobileTemplateCode() {
        return bindMobileTemplateCode;
    }

    public void setBindMobileTemplateCode(String bindMobileTemplateCode) {
        this.bindMobileTemplateCode = bindMobileTemplateCode;
    }

    public String getVerifyMobileTemplateCode() {
        return verifyMobileTemplateCode;
    }

    public void setVerifyMobileTemplateCode(String verifyMobileTemplateCode) {
        this.verifyMobileTemplateCode = verifyMobileTemplateCode;
    }

    public Integer getCodeExpireMinutes() {
        return codeExpireMinutes;
    }

    public void setCodeExpireMinutes(Integer codeExpireMinutes) {
        this.codeExpireMinutes = codeExpireMinutes;
    }
}
