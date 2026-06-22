package com.yunxi.one.payment;

import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import com.yunxi.one.common.api.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/user/payment")
public class UserPaymentController {

    private final AdminPlatformConfigService configService;

    public UserPaymentController(AdminPlatformConfigService configService) {
        this.configService = configService;
    }

    @GetMapping("/methods")
    public ApiResponse<List<PaymentMethodView>> listMethods() {
        List<PaymentMethodView> methods = new ArrayList<>();
        if (enabled("wechatEnabled") && wxPayReady()) {
            methods.add(new PaymentMethodView("WECHAT", "微信支付", config("wechatIconUrl", ""), true));
        }
        if (enabled("alipayEnabled") && alipayReady()) {
            methods.add(new PaymentMethodView("ALIPAY", "支付宝", config("alipayIconUrl", ""), true));
        }
        return ApiResponse.ok(methods);
    }

    private boolean enabled(String key) {
        return configService.getBooleanConfig("payment", key, false);
    }

    private String config(String key, String defaultValue) {
        return configService.findConfigValue("payment", key)
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .orElse(defaultValue);
    }

    private boolean wxPayReady() {
        return hasAny("wxpayAppId", "wechatAppId")
                && hasAny("wxpayMchId", "wechatMchId")
                && has("wxpayPrivateKey") && has("wxpayMerchantSerialNumber")
                && has("wxpayApiV3Key") && hasAny("wxpayNotifyUrl", "wechatNotifyUrl");
    }

    private boolean alipayReady() {
        return has("alipayAppId") && has("alipayPrivateKey")
                && hasAny("alipayAlipayPublicKey", "alipayPublicKey") && has("alipayNotifyUrl");
    }

    private boolean has(String key) {
        return configService.findConfigValue("payment", key).map(String::trim).filter(v -> !v.isBlank()).isPresent();
    }

    private boolean hasAny(String first, String second) {
        return has(first) || has(second);
    }
}
