package com.yunxi.ai.module.system.dto;

public class MailConfigSaveRequest {

    private String host;
    private Integer port;
    private String username;
    private String password;
    private String fromAddress;
    private String senderName;
    private Integer smtpAuth;
    private Integer starttlsEnable;
    private Integer sslEnable;
    private Integer codeExpireMinutes;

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

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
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
}
