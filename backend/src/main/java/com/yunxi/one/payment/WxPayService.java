package com.yunxi.one.payment;

import com.wechat.pay.java.core.Config;
import com.wechat.pay.java.core.RSAAutoCertificateConfig;
import com.wechat.pay.java.core.exception.ServiceException;
import com.wechat.pay.java.core.notification.NotificationConfig;
import com.wechat.pay.java.core.notification.NotificationParser;
import com.wechat.pay.java.core.notification.RequestParam;
import com.wechat.pay.java.service.payments.h5.H5Service;
import com.wechat.pay.java.service.payments.h5.model.*;
import com.wechat.pay.java.service.payments.model.Transaction;
import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import com.yunxi.one.common.api.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class WxPayService {

    private static final Logger log = LoggerFactory.getLogger(WxPayService.class);

    private final AdminPlatformConfigService configService;

    public WxPayService(AdminPlatformConfigService configService) {
        this.configService = configService;
    }

    // ─── Config helpers ──────────────────────────────────────────

    private String cfg(String key) {
        String value = configService.findConfigValue("payment", key).orElse("").trim();
        if (!value.isBlank()) {
            return value;
        }
        String legacyKey = switch (key) {
            case "wxpayAppId" -> "wechatAppId";
            case "wxpayMchId" -> "wechatMchId";
            case "wxpayNotifyUrl" -> "wechatNotifyUrl";
            default -> null;
        };
        return legacyKey == null ? "" : configService.findConfigValue("payment", legacyKey).orElse("").trim();
    }

    private Config buildConfig() {
        requireConfig("wxpayMchId", "商户号");
        requireConfig("wxpayPrivateKey", "商户私钥");
        requireConfig("wxpayMerchantSerialNumber", "商户证书序列号");
        requireConfig("wxpayApiV3Key", "API v3 密钥");
        return new RSAAutoCertificateConfig.Builder()
                .merchantId(cfg("wxpayMchId"))
                .privateKey(cfg("wxpayPrivateKey"))
                .merchantSerialNumber(cfg("wxpayMerchantSerialNumber"))
                .apiV3Key(cfg("wxpayApiV3Key"))
                .build();
    }

    private String requireConfig(String key, String label) {
        String value = cfg(key);
        if (value.isBlank()) {
            throw new BusinessException(40093, "微信支付配置不完整：" + label);
        }
        return value;
    }

    private H5Service getH5Service() {
        return new H5Service.Builder().config(buildConfig()).build();
    }

    private NotificationParser getNotificationParser() {
        return new NotificationParser((NotificationConfig) buildConfig());
    }

    // ─── Create H5 payment ───────────────────────────────────────

    /**
     * Create a WeChat Pay H5 order and return the h5_url for redirect.
     */
    public String createH5Payment(String outTradeNo, BigDecimal totalAmount, String description,
                                   String clientIp, String userAgent) {
        H5Service service = getH5Service();
        PrepayRequest request = new PrepayRequest();
        Amount amount = new Amount();
        final int totalCents;
        try {
            totalCents = totalAmount.movePointRight(2).intValueExact();
        } catch (ArithmeticException exception) {
            throw new BusinessException(40094, "支付金额精度无效");
        }
        if (totalCents <= 0) {
            throw new BusinessException(40094, "支付金额必须大于零");
        }
        amount.setTotal(totalCents); // 元 → 分
        amount.setCurrency("CNY");
        request.setAmount(amount);
        request.setAppid(requireConfig("wxpayAppId", "AppID"));
        request.setMchid(requireConfig("wxpayMchId", "商户号"));
        request.setDescription(description);
        request.setOutTradeNo(outTradeNo);
        request.setNotifyUrl(requireConfig("wxpayNotifyUrl", "回调地址"));

        // H5 scene info - detect device type from User-Agent
        SceneInfo sceneInfo = new SceneInfo();
        H5Info h5Info = new H5Info();
        h5Info.setType(detectDeviceType(userAgent));
        sceneInfo.setH5Info(h5Info);
        sceneInfo.setPayerClientIp(clientIp);
        request.setSceneInfo(sceneInfo);

        try {
            PrepayResponse response = service.prepay(request);
            log.info("WeChat Pay H5 order created: outTradeNo={}, h5Url={}", outTradeNo, response.getH5Url());
            return response.getH5Url();
        } catch (ServiceException e) {
            log.error("WeChat Pay H5 prepay failed: outTradeNo={}, statusCode={}, errorCode={}, errorMessage={}",
                    outTradeNo, e.getHttpStatusCode(), e.getErrorCode(), e.getErrorMessage());
            throw new RuntimeException("微信支付下单失败: " + e.getErrorMessage());
        }
    }

    /**
     * Detect device type from User-Agent for H5 scene info.
     */
    private String detectDeviceType(String userAgent) {
        if (userAgent == null) return "Wap";
        String ua = userAgent.toLowerCase();
        if (ua.contains("iphone") || ua.contains("ipad") || ua.contains("ipod")) {
            return "iOS";
        }
        if (ua.contains("android")) {
            return "Android";
        }
        return "Wap";
    }

    // ─── Parse notification ──────────────────────────────────────

    /**
     * Parse and verify WeChat Pay callback notification.
     * Returns the decrypted Transaction object if verification succeeds.
     */
    public Transaction parseNotification(String serialNumber, String body, String signature,
                                          String nonce, String timestamp) {
        NotificationParser parser = getNotificationParser();
        RequestParam requestParam = new RequestParam.Builder()
                .serialNumber(serialNumber)
                .body(body)
                .signature(signature)
                .nonce(nonce)
                .timestamp(timestamp)
                .build();
        return parser.parse(requestParam, Transaction.class);
    }

    // ─── Query order ─────────────────────────────────────────────

    /**
     * Query order status from WeChat Pay.
     */
    public Transaction queryOrder(String outTradeNo) {
        H5Service service = getH5Service();
        QueryOrderByOutTradeNoRequest request = new QueryOrderByOutTradeNoRequest();
        request.setOutTradeNo(outTradeNo);
        request.setMchid(cfg("wxpayMchId"));
        try {
            return service.queryOrderByOutTradeNo(request);
        } catch (ServiceException e) {
            log.error("WeChat Pay query order failed: outTradeNo={}, errorCode={}", outTradeNo, e.getErrorCode());
            throw new RuntimeException("微信支付查询订单失败: " + e.getErrorMessage());
        }
    }

    // ─── Close order ─────────────────────────────────────────────

    /**
     * Close an unpaid order.
     */
    public void closeOrder(String outTradeNo) {
        H5Service service = getH5Service();
        CloseOrderRequest request = new CloseOrderRequest();
        request.setOutTradeNo(outTradeNo);
        request.setMchid(cfg("wxpayMchId"));
        try {
            service.closeOrder(request);
        } catch (ServiceException e) {
            log.warn("Failed to close WeChat Pay order {}: {}", outTradeNo, e.getErrorMessage());
        }
    }

    public String getAppId() { return cfg("wxpayAppId"); }
    public String getMerchantId() { return cfg("wxpayMchId"); }
}
