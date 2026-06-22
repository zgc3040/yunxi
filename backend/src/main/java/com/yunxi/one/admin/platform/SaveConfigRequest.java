package com.yunxi.one.admin.platform;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SaveConfigRequest {
    @NotBlank
    @Size(max = 100)
    private String configKey;
    @Size(max = 3_000_000)
    private String configValue;

    public String getConfigKey() { return configKey; }
    public void setConfigKey(String configKey) { this.configKey = configKey; }
    public String getConfigValue() { return configValue; }
    public void setConfigValue(String configValue) { this.configValue = configValue; }
}
