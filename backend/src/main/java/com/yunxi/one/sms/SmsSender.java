package com.yunxi.one.sms;

import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import com.yunxi.one.auth.AuthProperties;
import com.yunxi.one.common.api.BusinessException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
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

    /**
     * 测试发送验证码，支持指定供应商（null 则用当前活跃供应商）
     */
    public SmsSendResult sendTestCode(String phone, String targetProvider) {
        String provider = (targetProvider != null && !targetProvider.isBlank())
                ? targetProvider
                : config("provider", properties.getSms().getProvider());
        SmsClient client = clients.get(provider.toLowerCase(Locale.ROOT));
        if (client == null) {
            throw new BusinessException(40087, "不支持的短信供应商：" + provider);
        }
        SmsProviderConfig config = loadConfigForProvider(provider, SmsScene.LOGIN_REGISTER);
        String code = "mock".equalsIgnoreCase(provider) ? "123456" : generateCode(config.getCodeLength());
        return client.sendCode(new SmsSendRequest(phone, code, SmsScene.LOGIN_REGISTER), config);
    }

    private SmsProviderConfig loadConfig(SmsScene scene) {
        String provider = config("provider", properties.getSms().getProvider());
        return loadConfigForProvider(provider, scene);
    }

    private SmsProviderConfig loadConfigForProvider(String provider, SmsScene scene) {
        String templateCode = configForProvider(provider, scene.getTemplateConfigKey(),
                configForProvider(provider, "defaultTemplateCode", configForProvider(provider, "templateCode", "")));
        return new SmsProviderConfig(
                boolConfig("enabled", true),
                provider,
                configForProvider(provider, "endpoint", "dypnsapi.aliyuncs.com"),
                configForProvider(provider, "accessKeyId", configForProvider(provider, "accessKey", "")),
                configForProvider(provider, "accessKeySecret", configForProvider(provider, "accessSecret", "")),
                configForProvider(provider, "signName", ""),
                templateCode,
                codeExpireSeconds(),
                configForProvider(provider, "schemeName", ""),
                configForProvider(provider, "countryCode", "86"),
                Math.max(4, Math.min(8, intConfig("codeLength", 6))),
                Math.max(1, intConfig("intervalSeconds", properties.getSms().getResendIntervalSeconds()))
        );
    }

    /**
     * 读取配置，优先读取 provider 前缀的 key（如 aliyun_accessKeyId），
     * 回退到无前缀的 key（如 accessKeyId），最后使用 fallback
     */
    private String config(String key, String fallback) {
        String provider = configService.findConfigValue("sms", "provider")
                .map(String::trim)
                .filter(v -> !v.isBlank())
                .orElse(properties.getSms().getProvider());
        return configForProvider(provider, key, fallback);
    }

    /** 读取指定供应商的配置，优先 provider 前缀 key，回退无前缀 key */
    private String configForProvider(String provider, String key, String fallback) {
        if (provider != null && !provider.isBlank()) {
            String prefixed = provider.toLowerCase() + "_" + key;
            String value = configService.findConfigValue("sms", prefixed)
                    .map(String::trim)
                    .filter(v -> !v.isBlank())
                    .orElse(null);
            if (value != null) return value;
        }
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

    private static String generateCode(int length) {
        int min = (int) Math.pow(10, length - 1);
        int max = (int) Math.pow(10, length) - 1;
        return String.valueOf(ThreadLocalRandom.current().nextInt(min, max + 1));
    }
}
