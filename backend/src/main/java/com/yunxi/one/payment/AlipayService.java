package com.yunxi.one.payment;

import com.alipay.api.AlipayApiException;
import com.alipay.api.AlipayClient;
import com.alipay.api.AlipayConfig;
import com.alipay.api.DefaultAlipayClient;
import com.alipay.api.internal.util.AlipaySignature;
import com.alipay.api.request.AlipayTradeCloseRequest;
import com.alipay.api.request.AlipayTradeQueryRequest;
import com.alipay.api.request.AlipayTradeWapPayRequest;
import com.alipay.api.response.AlipayTradeCloseResponse;
import com.alipay.api.response.AlipayTradeQueryResponse;
import com.alipay.api.response.AlipayTradeWapPayResponse;
import com.alipay.api.domain.AlipayTradeCloseModel;
import com.alipay.api.domain.AlipayTradeQueryModel;
import com.alipay.api.domain.AlipayTradeWapPayModel;
import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import com.yunxi.one.common.api.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;

@Service
public class AlipayService {

    private static final Logger log = LoggerFactory.getLogger(AlipayService.class);

    private final AdminPlatformConfigService configService;

    public AlipayService(AdminPlatformConfigService configService) {
        this.configService = configService;
    }

    // ─── Config helpers ──────────────────────────────────────────

    private String cfg(String key) {
        String value = configService.findConfigValue("payment", key).orElse("").trim();
        if (!value.isBlank()) {
            return value;
        }
        if ("alipayAlipayPublicKey".equals(key)) {
            return configService.findConfigValue("payment", "alipayPublicKey").orElse("").trim();
        }
        return "";
    }

    private AlipayConfig buildAlipayConfig() {
        AlipayConfig config = new AlipayConfig();
        config.setServerUrl("https://openapi.alipay.com/gateway.do");
        config.setAppId(requireConfig("alipayAppId", "AppID"));
        config.setPrivateKey(requireConfig("alipayPrivateKey", "应用私钥"));
        config.setAlipayPublicKey(requireConfig("alipayAlipayPublicKey", "支付宝公钥"));
        config.setFormat("json");
        config.setCharset("UTF-8");
        config.setSignType("RSA2");
        return config;
    }

    private String requireConfig(String key, String label) {
        String value = cfg(key);
        if (value.isBlank()) {
            throw new BusinessException(40093, "支付宝配置不完整：" + label);
        }
        return value;
    }

    private AlipayClient getClient() throws AlipayApiException {
        return new DefaultAlipayClient(buildAlipayConfig());
    }

    // ─── Create WAP payment ──────────────────────────────────────

    /**
     * Create a WAP payment and return the HTML form string.
     * Frontend should render this form to redirect user to Alipay.
     */
    public String createWapPayment(String outTradeNo, BigDecimal totalAmount, String subject,
                                    String quitUrl, String returnUrl) throws AlipayApiException {
        AlipayClient client = getClient();
        AlipayTradeWapPayRequest request = new AlipayTradeWapPayRequest();
        AlipayTradeWapPayModel model = new AlipayTradeWapPayModel();

        // Clean subject: remove special characters that Alipay rejects
        String cleanSubject = subject.replaceAll("[\\\\/=&#|]", " ")
                .replaceAll("\\s+", " ").trim();
        // Truncate to max 256 chars
        if (cleanSubject.length() > 256) {
            cleanSubject = cleanSubject.substring(0, 253) + "...";
        }

        model.setOutTradeNo(outTradeNo);
        model.setTotalAmount(totalAmount.toPlainString());
        model.setSubject(cleanSubject);
        model.setProductCode("QUICK_WAP_WAY");
        model.setQuitUrl(quitUrl);

        // Set order timeout: 30 minutes from now
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        model.setTimeExpire(sdf.format(new Date(System.currentTimeMillis() + 30 * 60 * 1000)));

        request.setBizModel(model);
        request.setNotifyUrl(requireConfig("alipayNotifyUrl", "异步回调地址"));
        request.setReturnUrl(returnUrl);

        AlipayTradeWapPayResponse response = client.pageExecute(request, "POST");
        if (!response.isSuccess()) {
            log.error("Alipay WAP payment creation failed: code={}, msg={}, subMsg={}",
                    response.getCode(), response.getMsg(), response.getSubMsg());
            throw new AlipayApiException("创建支付订单失败: " + response.getMsg());
        }
        return response.getBody();
    }

    // ─── Verify async notification ───────────────────────────────

    /**
     * Verify the signature of an async notification from Alipay.
     */
    public boolean verifyNotify(Map<String, String> params) {
        try {
            return AlipaySignature.rsaCheckV1(params, cfg("alipayAlipayPublicKey"), "UTF-8", "RSA2");
        } catch (AlipayApiException e) {
            log.error("Alipay notify signature verification failed", e);
            return false;
        }
    }

    // ─── Query order ─────────────────────────────────────────────

    /**
     * Query order status from Alipay.
     */
    public AlipayTradeQueryResponse queryOrder(String outTradeNo) throws AlipayApiException {
        AlipayClient client = getClient();
        AlipayTradeQueryRequest request = new AlipayTradeQueryRequest();
        AlipayTradeQueryModel model = new AlipayTradeQueryModel();
        model.setOutTradeNo(outTradeNo);
        request.setBizModel(model);
        return client.execute(request);
    }

    // ─── Close order ─────────────────────────────────────────────

    /**
     * Close an unpaid order.
     */
    public void closeOrder(String outTradeNo) throws AlipayApiException {
        AlipayClient client = getClient();
        AlipayTradeCloseRequest request = new AlipayTradeCloseRequest();
        AlipayTradeCloseModel model = new AlipayTradeCloseModel();
        model.setOutTradeNo(outTradeNo);
        request.setBizModel(model);
        AlipayTradeCloseResponse response = client.execute(request);
        if (!response.isSuccess()) {
            log.warn("Failed to close Alipay order {}: {}", outTradeNo, response.getMsg());
        }
    }

    public String getNotifyUrl() {
        return cfg("alipayNotifyUrl");
    }

    public String getReturnUrl() {
        return cfg("alipayReturnUrl");
    }

    public String getAppId() {
        return cfg("alipayAppId");
    }

    public String getSellerId() {
        return cfg("alipaySellerId");
    }
}
