package com.yunxi.one.sms;

import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import com.yunxi.one.auth.AuthProperties;
import com.yunxi.one.common.api.BusinessException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class SmsSender {
    private final AuthProperties properties;
    private final AdminPlatformConfigService configService;
    private final Map<String, SmsClient> clients;

    public SmsSender(AuthProperties properties, AdminPlatformConfigService configService, List<SmsClient> clients) {
        this.properties = properties;
        this.configService = configService;
        this.clients = clients.stream().collect(Collectors.toMap(
                client -> client.provider().toLowerCase(Locale.ROOT),
                Function.identity()
        ));
    }

    public SmsSendResult sendCode(String phone, String code, SmsScene scene) {
        SmsProviderConfig config = loadConfig(scene);
        if (!config.isEnabled()) {
            throw new BusinessException(40088, "短信服务未启用");
        }
        SmsClient client = clients.get(config.getProvider().toLowerCase(Locale.ROOT));
        if (client == null) {
            throw new BusinessException(40087, "不支持的短信供应商：" + config.getProvider());
        }
        return client.sendCode(new SmsSendRequest(phone, code, scene), config);
    }

    public boolean verifyCode(String phone, String code, SmsScene scene) {
        SmsProviderConfig config = loadConfig(scene);
        if (!config.isEnabled()) {
            throw new BusinessException(40088, "短信服务未启用");
        }
        SmsClient client = clients.get(config.getProvider().toLowerCase(Locale.ROOT));
        if (client == null) {
            throw new BusinessException(40087, "不支持的短信供应商：" + config.getProvider());
        }
        return client.verifyCode(phone, code, scene, config);
    }

    public boolean isMockProvider() {
        return "mock".equalsIgnoreCase(config("provider", properties.getSms().getProvider()));
    }

    public int codeExpireSeconds() {
        return Math.max(60, intConfig("codeExpireSeconds",
                intConfig("expireSeconds", properties.getSms().getCodeExpireSeconds())));
    }

    private SmsProviderConfig loadConfig(SmsScene scene) {
        String provider = config("provider", properties.getSms().getProvider());
        String templateCode = config(scene.getTemplateConfigKey(),
                config("defaultTemplateCode", config("templateCode", "")));
        return new SmsProviderConfig(
                boolConfig("enabled", true),
                provider,
                config("endpoint", "dypnsapi.aliyuncs.com"),
                config("accessKeyId", config("accessKey", "")),
                config("accessKeySecret", config("accessSecret", "")),
                config("signName", ""),
                templateCode,
                codeExpireSeconds(),
                config("schemeName", ""),
                config("countryCode", "86"),
                Math.max(4, Math.min(8, intConfig("codeLength", 6))),
                Math.max(1, intConfig("intervalSeconds", properties.getSms().getResendIntervalSeconds()))
        );
    }

    private String config(String key, String fallback) {
        return configService.findConfigValue("sms", key)
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .orElse(fallback);
    }

    private int intConfig(String key, int fallback) {
        return configService.getIntConfig("sms", key, fallback);
    }

    private boolean boolConfig(String key, boolean fallback) {
        return configService.getBooleanConfig("sms", key, fallback);
    }
}
