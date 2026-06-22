package com.yunxi.one.payment;

import com.yunxi.one.subscription.SubscriptionService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * Public endpoints for Alipay callbacks (no authentication required).
 */
@RestController
@RequestMapping("/api/public/payment/alipay")
public class AlipayCallbackController {

    private static final Logger log = LoggerFactory.getLogger(AlipayCallbackController.class);

    private final AlipayService alipayService;
    private final SubscriptionService subscriptionService;

    public AlipayCallbackController(AlipayService alipayService, SubscriptionService subscriptionService) {
        this.alipayService = alipayService;
        this.subscriptionService = subscriptionService;
    }

    /**
     * Async notification from Alipay after payment is completed.
     * Must return "success" for Alipay to stop retrying.
     */
    @PostMapping("/notify")
    public String notify(HttpServletRequest request) {
        Map<String, String> params = new HashMap<>();
        request.getParameterMap().forEach((key, values) -> {
            if (values != null && values.length > 0) {
                params.put(key, values[0]);
            }
        });

        log.info("Alipay notify received: outTradeNo={}, tradeStatus={}",
                params.get("out_trade_no"), params.get("trade_status"));

        // 1. Verify signature
        if (!alipayService.verifyNotify(params)) {
            log.error("Alipay notify signature verification failed");
            return "failure";
        }

        // 2. Verify app_id matches configured app ID
        String appId = params.get("app_id");
        String configuredAppId = alipayService.getAppId();
        if (appId == null || appId.isBlank() || !appId.equals(configuredAppId)) {
            log.error("Alipay notify: app_id mismatch, received={}, configured={}", appId, configuredAppId);
            return "failure";
        }

        // 2.5 Verify seller_id matches configured seller ID
        String sellerId = params.get("seller_id");
        String configuredSellerId = alipayService.getSellerId();
        if (configuredSellerId != null && !configuredSellerId.isBlank()) {
            if (sellerId == null || sellerId.isBlank() || !sellerId.equals(configuredSellerId)) {
                log.error("Alipay notify: seller_id mismatch, received={}, configured={}", sellerId, configuredSellerId);
                return "failure";
            }
        }

        // 3. Process business logic
        String outTradeNo = params.get("out_trade_no");
        String tradeNo = params.get("trade_no");
        String tradeStatus = params.get("trade_status");
        String totalAmount = params.get("total_amount");

        try {
            subscriptionService.handleAlipayNotify(outTradeNo, tradeNo, tradeStatus, totalAmount);
            return "success";
        } catch (Exception e) {
            log.error("Alipay notify processing failed", e);
            return "failure";
        }
    }
}