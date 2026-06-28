package com.yunxi.one.admin;

import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.security.RequireAdmin;
import com.yunxi.one.sms.SmsClient;
import com.yunxi.one.sms.SmsSender;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/admin/sms")
@RequireAdmin
public class SmsProviderController {

    private final Map<String, SmsClient> clients;
    private final AdminPlatformConfigService configService;
    private final SmsSender smsSender;

    public SmsProviderController(List<SmsClient> clientList,
                                  AdminPlatformConfigService configService,
                                  SmsSender smsSender) {
        this.clients = new LinkedHashMap<>();
        for (SmsClient c : clientList) {
            this.clients.put(c.provider().toLowerCase(), c);
        }
        this.configService = configService;
        this.smsSender = smsSender;
    }

    /** 获取所有供应商列表（内置 + 用户添加的） */
    @GetMapping("/providers")
    public ApiResponse<List<Map<String, Object>>> listProviders() {
        String activeProvider = configService.findConfigValue("sms", "provider").orElse("aliyun");
        List<Map<String, Object>> result = new ArrayList<>();

        // 内置供应商（有 SmsClient 实现），跳过已移除的
        String removedBuiltins = configService.findConfigValue("sms", "_removedBuiltins").orElse("");
        Set<String> removed = new HashSet<>(Arrays.asList(removedBuiltins.split(",")));

        for (var entry : clients.entrySet()) {
            String key = entry.getKey();
            if (removed.contains(key)) continue;
            Map<String, Object> info = buildProviderInfo(key, activeProvider);
            result.add(info);
        }

        // 用户添加的供应商（从 platform_config 读取）
        String customProviders = configService.findConfigValue("sms", "_customProviders").orElse("");
        if (!customProviders.isBlank()) {
            for (String provider : customProviders.split(",")) {
                String pk = provider.trim().toLowerCase();
                if (pk.isBlank() || clients.containsKey(pk)) continue;
                Map<String, Object> info = buildProviderInfo(pk, activeProvider);
                result.add(info);
            }
        }

        return ApiResponse.ok(result);
    }

    /** 获取可添加的供应商模板列表 */
    @GetMapping("/templates")
    public ApiResponse<List<Map<String, Object>>> listTemplates() {
        return ApiResponse.ok(PROVIDER_TEMPLATES);
    }

    /** 添加供应商（从模板创建） */
    @PostMapping("/providers")
    public ApiResponse<Void> addProvider(@RequestBody Map<String, String> body) {
        String templateId = body.get("templateId");
        if (templateId == null || templateId.isBlank()) {
            return ApiResponse.error(40000, "请选择供应商模板");
        }

        Map<String, Object> template = PROVIDER_TEMPLATES.stream()
                .filter(t -> templateId.equals(t.get("id")))
                .findFirst().orElse(null);
        if (template == null) {
            return ApiResponse.error(40000, "未知的供应商模板");
        }

        String providerKey = ((String) template.get("id")).toLowerCase();

        // 检查是否已存在
        if (isCustomProvider(providerKey)) {
            return ApiResponse.error(40074, "该供应商已存在");
        }

        // 如果是之前移除的内置供应商，恢复它
        if (REMOVABLE_BUILTINS.contains(providerKey)) {
            String removed = configService.findConfigValue("sms", "_removedBuiltins").orElse("");
            List<String> list = new ArrayList<>();
            for (String s : removed.split(",")) {
                if (!s.trim().toLowerCase().equals(providerKey) && !s.trim().isBlank()) {
                    list.add(s.trim());
                }
            }
            configService.setConfig("sms", "_removedBuiltins", String.join(",", list));
            return ApiResponse.ok();
        }

        // 添加到自定义供应商列表
        String existing = configService.findConfigValue("sms", "_customProviders").orElse("");
        String updated = existing.isBlank() ? providerKey : existing + "," + providerKey;
        configService.setConfig("sms", "_customProviders", updated);

        return ApiResponse.ok();
    }

    /** 删除供应商 */
    @DeleteMapping("/providers/{provider}")
    public ApiResponse<Void> removeProvider(@PathVariable String provider) {
        String key = provider.toLowerCase();

        if (REMOVABLE_BUILTINS.contains(key)) {
            // 标记为已移除（隐藏）
            String existing = configService.findConfigValue("sms", "_removedBuiltins").orElse("");
            if (!Arrays.asList(existing.split(",")).contains(key)) {
                configService.setConfig("sms", "_removedBuiltins", existing.isBlank() ? key : existing + "," + key);
            }
        } else if (isCustomProvider(key)) {
            // 从自定义列表移除
            String existing = configService.findConfigValue("sms", "_customProviders").orElse("");
            List<String> list = new ArrayList<>();
            for (String s : existing.split(",")) {
                if (!s.trim().toLowerCase().equals(key) && !s.trim().isBlank()) {
                    list.add(s.trim());
                }
            }
            configService.setConfig("sms", "_customProviders", String.join(",", list));
        } else {
            return ApiResponse.error(40074, "供应商不存在");
        }

        // 如果是当前活跃供应商，切回 aliyun
        String active = configService.findConfigValue("sms", "provider").orElse("aliyun");
        if (key.equals(active.toLowerCase())) {
            configService.setConfig("sms", "provider", "aliyun");
        }

        return ApiResponse.ok();
    }

    /** 获取指定供应商的配置值 */
    @GetMapping("/providers/{provider}/config")
    public ApiResponse<Map<String, String>> getProviderConfig(@PathVariable String provider) {
        Map<String, String> config = new LinkedHashMap<>();
        String prefix = provider.toLowerCase() + "_";
        Set<String> keys = getProviderFieldKeys(provider);

        for (String key : keys) {
            String value = configService.findConfigValue("sms", prefix + key)
                    .orElseGet(() -> configService.findConfigValue("sms", key).orElse(""));
            if (key.toLowerCase().contains("secret") && !value.isBlank()) {
                config.put(key, "__CONFIGURED__");
            } else {
                config.put(key, value);
            }
        }

        return ApiResponse.ok(config);
    }

    /** 保存指定供应商的配置 */
    @PostMapping("/providers/{provider}/config")
    public ApiResponse<Void> saveProviderConfig(@PathVariable String provider,
                                                 @RequestBody Map<String, String> config) {
        String prefix = provider.toLowerCase() + "_";

        for (var entry : config.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();

            // 密钥字段：__CONFIGURED__ 或留空则不更新
            if (key.toLowerCase().contains("secret")) {
                if ("__CONFIGURED__".equals(value) || value == null || value.isBlank()) {
                    continue;
                }
            }

            configService.setConfig("sms", prefix + key, value);
        }

        return ApiResponse.ok();
    }

    /** 切换当前使用的供应商 */
    @PutMapping("/providers/active")
    public ApiResponse<Void> switchProvider(@RequestBody Map<String, String> body) {
        String provider = body.get("provider");
        if (provider == null || provider.isBlank()) {
            return ApiResponse.error(40000, "供应商不能为空");
        }

        configService.setConfig("sms", "provider", provider.toLowerCase());
        configService.setConfig("sms", "enabled", "true");
        return ApiResponse.ok();
    }

    /** 测试发送验证码（支持指定供应商） */
    @PostMapping("/providers/test")
    public ApiResponse<Void> testSend(@RequestBody Map<String, String> body) {
        String phone = body.get("phone");
        if (phone == null || phone.isBlank()) {
            return ApiResponse.error(40000, "手机号不能为空");
        }
        String provider = body.get("provider");
        smsSender.sendTestCode(phone, provider);
        return ApiResponse.ok();
    }

    // ─── Internal ──────────────────────────────────────────

    private boolean isCustomProvider(String key) {
        String custom = configService.findConfigValue("sms", "_customProviders").orElse("");
        return Arrays.stream(custom.split(","))
                .anyMatch(s -> s.trim().toLowerCase().equals(key));
    }

    private Map<String, Object> buildProviderInfo(String providerKey, String activeProvider) {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("provider", providerKey);
        info.put("active", providerKey.equalsIgnoreCase(activeProvider));
        info.put("builtin", clients.containsKey(providerKey) && !REMOVABLE_BUILTINS.contains(providerKey));

        if ("mock".equals(providerKey)) {
            info.put("name", "Mock 调试");
            info.put("description", "开发测试用，不发送真实短信，验证码固定为 123456");
            info.put("fields", List.of());
            info.put("configured", true);
        } else {
            // 从模板中查找（包括 aliyun、tencent 等）
            Map<String, Object> template = PROVIDER_TEMPLATES.stream()
                    .filter(t -> providerKey.equals(t.get("id")))
                    .findFirst().orElse(null);
            if (template != null) {
                info.put("name", template.get("name"));
                info.put("description", template.get("description"));
                // 给每个字段添加 configured 标记
                List<Map<String, Object>> rawFields = (List<Map<String, Object>>) template.get("fields");
                List<Map<String, Object>> enriched = new ArrayList<>();
                for (Map<String, Object> f : rawFields) {
                    Map<String, Object> ef = new LinkedHashMap<>(f);
                    String val = configService.findConfigValue("sms", providerKey + "_" + (String) f.get("key"))
                            .or(() -> configService.findConfigValue("sms", (String) f.get("key")))
                            .orElse("");
                    ef.put("configured", !val.isBlank());
                    enriched.add(ef);
                }
                info.put("fields", enriched);
                boolean allRequiredConfigured = rawFields.stream()
                        .filter(f -> Boolean.TRUE.equals(f.get("required")))
                        .allMatch(f -> checkConfigured(providerKey, (String) f.get("key")));
                info.put("configured", allRequiredConfigured);
            } else {
                info.put("name", providerKey);
                info.put("description", "自定义供应商");
                info.put("fields", List.of());
                info.put("configured", false);
            }
        }

        return info;
    }

    private boolean checkConfigured(String provider, String... keys) {
        String prefix = provider + "_";
        for (String key : keys) {
            String val = configService.findConfigValue("sms", prefix + key)
                    .or(() -> configService.findConfigValue("sms", key))
                    .orElse("");
            if (val.isBlank()) return false;
        }
        return true;
    }

    private Set<String> getProviderFieldKeys(String provider) {
        // 从模板获取字段 keys
        Map<String, Object> template = PROVIDER_TEMPLATES.stream()
                .filter(t -> provider.equals(t.get("id")))
                .findFirst().orElse(null);
        if (template != null) {
            List<Map<String, Object>> fields = (List<Map<String, Object>>) template.get("fields");
            Set<String> keys = new LinkedHashSet<>();
            for (Map<String, Object> f : fields) {
                keys.add((String) f.get("key"));
            }
            return keys;
        }
        // 内置供应商用默认 keys
        return ALL_FIELD_KEYS;
    }

    private static Map<String, Object> fieldInfo(String key, String label, boolean required, String placeholder, String group) {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("key", key);
        info.put("label", label);
        info.put("required", required);
        info.put("placeholder", placeholder);
        info.put("secret", key.toLowerCase().contains("secret"));
        info.put("group", group);
        return info;
    }

    private static final Set<String> ALL_FIELD_KEYS = Set.of(
            "endpoint", "accessKeyId", "accessKey", "accessKeySecret", "accessSecret",
            "schemeName", "signName", "defaultTemplateCode", "templateCode",
            "countryCode", "loginTemplateCode", "changePhoneTemplateCode",
            "resetPasswordTemplateCode", "bindNewPhoneTemplateCode", "verifyBindPhoneTemplateCode"
    );

    // ─── Provider Templates ──────────────────────────────────────────

    private static final Set<String> REMOVABLE_BUILTINS = Set.of("mock");

    private static final List<Map<String, Object>> PROVIDER_TEMPLATES = List.of(
            Map.of(
                    "id", "aliyun",
                    "name", "阿里云号码认证",
                    "description", "阿里云短信验证码服务，支持号码认证和模板短信",
                    "fields", List.of(
                            fieldInfo("endpoint", "接口地址", true, "https://dypnsapi.aliyuncs.com/", "basic"),
                            fieldInfo("accessKeyId", "AccessKey ID", true, "", "basic"),
                            fieldInfo("accessKeySecret", "AccessKey Secret", true, "", "basic"),
                            fieldInfo("schemeName", "方案名称", false, "留空使用默认方案", "basic"),
                            fieldInfo("signName", "短信签名", true, "", "basic"),
                            fieldInfo("defaultTemplateCode", "默认模板编号", true, "例如：100001", "basic"),
                            fieldInfo("countryCode", "国家码", false, "86", "basic"),
                            fieldInfo("loginTemplateCode", "登录/注册模板", false, "留空使用默认模板", "template"),
                            fieldInfo("changePhoneTemplateCode", "修改绑定手机号模板", false, "留空使用默认模板", "template"),
                            fieldInfo("resetPasswordTemplateCode", "重置密码模板", false, "留空使用默认模板", "template"),
                            fieldInfo("bindNewPhoneTemplateCode", "绑定新手机号模板", false, "留空使用默认模板", "template"),
                            fieldInfo("verifyBindPhoneTemplateCode", "验证绑定手机号模板", false, "留空使用默认模板", "template")
                    )
            ),
            Map.of(
                    "id", "mock",
                    "name", "Mock 调试",
                    "description", "开发测试用，不发送真实短信，验证码固定为 123456",
                    "fields", List.of()
            ),
            Map.of(
                    "id", "tencent",
                    "name", "腾讯云短信",
                    "description", "腾讯云 SMS 服务，支持国内短信验证码",
                    "fields", List.of(
                            fieldInfo("endpoint", "API 域名", true, "sms.tencentcloudapi.com", "basic"),
                            fieldInfo("accessKeyId", "SecretId", true, "", "basic"),
                            fieldInfo("accessKeySecret", "SecretKey", true, "", "basic"),
                            fieldInfo("signName", "短信签名", true, "", "basic"),
                            fieldInfo("defaultTemplateCode", "默认模板ID", true, "例如：1234567", "basic"),
                            fieldInfo("sdkAppId", "SdkAppId", true, "短信应用ID", "basic"),
                            fieldInfo("countryCode", "国家码", false, "86", "basic"),
                            fieldInfo("loginTemplateCode", "登录/注册模板", false, "留空使用默认模板", "template"),
                            fieldInfo("changePhoneTemplateCode", "修改绑定手机号模板", false, "留空使用默认模板", "template"),
                            fieldInfo("resetPasswordTemplateCode", "重置密码模板", false, "留空使用默认模板", "template"),
                            fieldInfo("bindNewPhoneTemplateCode", "绑定新手机号模板", false, "留空使用默认模板", "template"),
                            fieldInfo("verifyBindPhoneTemplateCode", "验证绑定手机号模板", false, "留空使用默认模板", "template")
                    )
            ),
            Map.of(
                    "id", "qiniu",
                    "name", "七牛云短信",
                    "description", "七牛云 SMS 服务，支持国内短信验证码",
                    "fields", List.of(
                            fieldInfo("endpoint", "API 域名", true, "sms.qiniuapi.com", "basic"),
                            fieldInfo("accessKeyId", "AccessKey", true, "", "basic"),
                            fieldInfo("accessKeySecret", "SecretKey", true, "", "basic"),
                            fieldInfo("signName", "短信签名", true, "", "basic"),
                            fieldInfo("defaultTemplateCode", "模板ID", true, "", "basic"),
                            fieldInfo("countryCode", "国家码", false, "86", "basic"),
                            fieldInfo("loginTemplateCode", "登录/注册模板", false, "留空使用默认模板", "template"),
                            fieldInfo("changePhoneTemplateCode", "修改绑定手机号模板", false, "留空使用默认模板", "template"),
                            fieldInfo("resetPasswordTemplateCode", "重置密码模板", false, "留空使用默认模板", "template"),
                            fieldInfo("bindNewPhoneTemplateCode", "绑定新手机号模板", false, "留空使用默认模板", "template"),
                            fieldInfo("verifyBindPhoneTemplateCode", "验证绑定手机号模板", false, "留空使用默认模板", "template")
                    )
            ),
            Map.of(
                    "id", "unisms",
                    "name", "合一短信",
                    "description", "聚合多家短信通道，自动切换，无需对接多个供应商",
                    "fields", List.of(
                            fieldInfo("endpoint", "API 域名", true, "unisms.apistd.com", "basic"),
                            fieldInfo("accessKeyId", "AccessKey", true, "", "basic"),
                            fieldInfo("accessKeySecret", "SecretKey", true, "", "basic"),
                            fieldInfo("signName", "短信签名", true, "", "basic"),
                            fieldInfo("defaultTemplateCode", "模板ID", true, "", "basic"),
                            fieldInfo("countryCode", "国家码", false, "86", "basic"),
                            fieldInfo("loginTemplateCode", "登录/注册模板", false, "留空使用默认模板", "template"),
                            fieldInfo("changePhoneTemplateCode", "修改绑定手机号模板", false, "留空使用默认模板", "template"),
                            fieldInfo("resetPasswordTemplateCode", "重置密码模板", false, "留空使用默认模板", "template"),
                            fieldInfo("bindNewPhoneTemplateCode", "绑定新手机号模板", false, "留空使用默认模板", "template"),
                            fieldInfo("verifyBindPhoneTemplateCode", "验证绑定手机号模板", false, "留空使用默认模板", "template")
                    )
            ),
            Map.of(
                    "id", "custom",
                    "name", "自定义供应商",
                    "description", "自定义 HTTP 短信接口，支持任意短信服务商",
                    "fields", List.of(
                            fieldInfo("endpoint", "API 地址", true, "https://sms-api.example.com/send", "basic"),
                            fieldInfo("accessKeyId", "App ID / Key", true, "", "basic"),
                            fieldInfo("accessKeySecret", "App Secret", true, "", "basic"),
                            fieldInfo("signName", "短信签名", false, "", "basic"),
                            fieldInfo("defaultTemplateCode", "模板ID", false, "", "basic"),
                            fieldInfo("countryCode", "国家码", false, "86", "basic"),
                            fieldInfo("loginTemplateCode", "登录/注册模板", false, "留空使用默认模板", "template"),
                            fieldInfo("changePhoneTemplateCode", "修改绑定手机号模板", false, "留空使用默认模板", "template"),
                            fieldInfo("resetPasswordTemplateCode", "重置密码模板", false, "留空使用默认模板", "template"),
                            fieldInfo("bindNewPhoneTemplateCode", "绑定新手机号模板", false, "留空使用默认模板", "template"),
                            fieldInfo("verifyBindPhoneTemplateCode", "验证绑定手机号模板", false, "留空使用默认模板", "template")
                    )
            )
    );
}
