package com.yunxi.one.payment;

import com.wechat.pay.java.service.payments.model.Transaction;
import com.yunxi.one.platform.MailService;
import com.yunxi.one.subscription.SubscriptionService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.BufferedReader;

/**
 * Public endpoints for WeChat Pay callbacks (no authentication required).
 */
@RestController
@RequestMapping("/api/public/payment/wxpay")
public class WxPayCallbackController {

    private static final Logger log = LoggerFactory.getLogger(WxPayCallbackController.class);

    private final WxPayService wxPayService;
    private final SubscriptionService subscriptionService;
    private final MailService mailService;

    public WxPayCallbackController(WxPayService wxPayService, SubscriptionService subscriptionService,
                                    MailService mailService) {
        this.wxPayService = wxPayService;
        this.subscriptionService = subscriptionService;
        this.mailService = mailService;
    }

    /**
     * Async notification from WeChat Pay after payment is completed.
     * Must return HTTP 200 with specific JSON for WeChat to stop retrying.
     */
    @PostMapping("/notify")
    public ResponseEntity<String> notify(HttpServletRequest request) {
        try {
            // Read headers
            String serialNumber = request.getHeader("Wechatpay-Serial");
            String signature = request.getHeader("Wechatpay-Signature");
            String nonce = request.getHeader("Wechatpay-Nonce");
            String timestamp = request.getHeader("Wechatpay-Timestamp");

            // Read body
            StringBuilder body = new StringBuilder();
            try (BufferedReader reader = request.getReader()) {
                String line;
                while ((line = reader.readLine()) != null) {
                    body.append(line);
                }
            }

            log.info("WeChat Pay notify received: serial={}, timestamp={}", serialNumber, timestamp);

            if (serialNumber == null || signature == null || nonce == null || timestamp == null) {
                log.error("WeChat Pay notify: missing required headers");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body("{\"code\":\"FAIL\",\"message\":\"Missing headers\"}");
            }

            // Parse and verify notification
            Transaction transaction = wxPayService.parseNotification(
                    serialNumber, body.toString(), signature, nonce, timestamp);

            log.info("WeChat Pay notify parsed: outTradeNo={}, tradeState={}, transactionId={}",
                    transaction.getOutTradeNo(), transaction.getTradeState(), transaction.getTransactionId());

            if (!wxPayService.getAppId().equals(transaction.getAppid())
                    || !wxPayService.getMerchantId().equals(transaction.getMchid())) {
                log.error("WeChat Pay notify merchant identity mismatch");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body("{\"code\":\"FAIL\",\"message\":\"Merchant mismatch\"}");
            }

            // Process business logic
            if ("SUCCESS".equals(transaction.getTradeState().name())) {
                subscriptionService.handleWxPayNotify(
                        transaction.getOutTradeNo(),
                        transaction.getTransactionId(),
                        transaction.getTradeState().name(),
                        transaction.getAmount() != null ? transaction.getAmount().getPayerTotal() : null);
            }

            return ResponseEntity.ok("{\"code\":\"SUCCESS\",\"message\":\"OK\"}");
        } catch (Exception e) {
            log.error("WeChat Pay notify processing failed", e);
            mailService.sendPaymentAlert("微信支付", null, "回调处理失败", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("{\"code\":\"FAIL\",\"message\":\"Internal error\"}");
        }
    }
}
