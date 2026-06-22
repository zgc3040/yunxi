package com.yunxi.one.admin.platform;

public class PlatformConfigView {
    private final String configKey;
    private final String configValue;
    private final boolean configured;

    public PlatformConfigView(String configKey, String configValue) {
        this(configKey, configValue, configValue != null && !configValue.isBlank());
    }

    public PlatformConfigView(String configKey, String configValue, boolean configured) {
        this.configKey = configKey;
        this.configValue = configValue;
        this.configured = configured;
    }

    public String getConfigKey() { return configKey; }
    public String getConfigValue() { return configValue; }
    public boolean isConfigured() { return configured; }
}
