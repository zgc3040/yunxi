package com.yunxi.ai.module.system.dto;

public class MailConfigResponse {

    private String host;
    private Integer port;
    private String username;
    private String fromAddress;
    private String senderName;
    private Integer smtpAuth;
    private Integer starttlsEnable;
    private Integer sslEnable;
    private Integer codeExpireMinutes;
    private Boolean passwordConfigured;

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public Integer getPort() {
        return port;
    }

    public void setPort(Integer port) {
        this.port = port;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getFromAddress() {
        return fromAddress;
    }

    public void setFromAddress(String fromAddress) {
        this.fromAddress = fromAddress;
    }

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public Integer getSmtpAuth() {
        return smtpAuth;
    }

    public void setSmtpAuth(Integer smtpAuth) {
        this.smtpAuth = smtpAuth;
    }

    public Integer getStarttlsEnable() {
        return starttlsEnable;
    }

    public void setStarttlsEnable(Integer starttlsEnable) {
        this.starttlsEnable = starttlsEnable;
    }

    public Integer getSslEnable() {
        return sslEnable;
    }

    public void setSslEnable(Integer sslEnable) {
        this.sslEnable = sslEnable;
    }

    public Integer getCodeExpireMinutes() {
        return codeExpireMinutes;
    }

    public void setCodeExpireMinutes(Integer codeExpireMinutes) {
        this.codeExpireMinutes = codeExpireMinutes;
    }

    public Boolean getPasswordConfigured() {
        return passwordConfigured;
    }

    public void setPasswordConfigured(Boolean passwordConfigured) {
        this.passwordConfigured = passwordConfigured;
    }
}
