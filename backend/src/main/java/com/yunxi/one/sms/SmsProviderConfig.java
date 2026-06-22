package com.yunxi.one.sms;

public class SmsProviderConfig {
    private final boolean enabled;
    private final String provider;
    private final String endpoint;
    private final String accessKeyId;
    private final String accessKeySecret;
    private final String signName;
    private final String templateCode;
    private final int expireSeconds;
    private final String schemeName;
    private final String countryCode;
    private final int codeLength;
    private final int intervalSeconds;

    public SmsProviderConfig(boolean enabled, String provider, String endpoint, String accessKeyId,
                             String accessKeySecret, String signName, String templateCode, int expireSeconds,
                             String schemeName, String countryCode, int codeLength,
                             int intervalSeconds) {
        this.enabled = enabled;
        this.provider = provider;
        this.endpoint = endpoint;
        this.accessKeyId = accessKeyId;
        this.accessKeySecret = accessKeySecret;
        this.signName = signName;
        this.templateCode = templateCode;
        this.expireSeconds = expireSeconds;
        this.schemeName = schemeName;
        this.countryCode = countryCode;
        this.codeLength = codeLength;
        this.intervalSeconds = intervalSeconds;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public String getProvider() {
        return provider;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public String getAccessKeyId() {
        return accessKeyId;
    }

    public String getAccessKeySecret() {
        return accessKeySecret;
    }

    public String getSignName() {
        return signName;
    }

    public String getTemplateCode() {
        return templateCode;
    }

    public int getExpireSeconds() {
        return expireSeconds;
    }

    public String getSchemeName() {
        return schemeName;
    }

    public String getCountryCode() {
        return countryCode;
    }

    public int getCodeLength() {
        return codeLength;
    }

    public int getIntervalSeconds() {
        return intervalSeconds;
    }
}
