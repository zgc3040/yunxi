package com.yunxi.one.payment;

import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.api.BusinessException;
import com.yunxi.one.common.security.UserContextHolder;
import com.yunxi.one.subscription.SubscriptionService;
import com.yunxi.one.subscription.dto.SubscriptionOrderView;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.Map;

@RestController
@RequestMapping("/api/user/payment/alipay")
public class AlipayController {

    private final AlipayService alipayService;
    private final SubscriptionService subscriptionService;
    private final URI paymentFrontendOrigin;

    public AlipayController(AlipayService alipayService, SubscriptionService subscriptionService,
                            @Value("${app.payment.frontend-origin:https://niuma.tech}") String paymentFrontendOrigin) {
        this.alipayService = alipayService;
        this.subscriptionService = subscriptionService;
        this.paymentFrontendOrigin = requireOrigin(paymentFrontendOrigin);
    }

    private Long currentUserId() {
        return UserContextHolder.get()
                .map(u -> u.getUserId())
                .orElseThrow(() -> new BusinessException(40001, "未登录"));
    }

    /**
     * Create Alipay payment and return the HTML form.
     * Frontend renders this form to redirect to Alipay.
     */
    @PostMapping("/create")
    public ApiResponse<Map<String, String>> createPayment(@RequestBody Map<String, String> body) {
        String planCode = body.get("planCode");
        if (planCode == null || planCode.isBlank()) {
            throw new BusinessException(40010, "套餐不能为空");
        }
        String quitUrl = requirePaymentUrl(body.get("quitUrl"), "/subscribe", "支付取消地址");
        String configuredReturnUrl = alipayService.getReturnUrl();
        String requestedReturnUrl = body.get("returnUrl");
        String returnUrl = requirePaymentUrl(
                requestedReturnUrl == null || requestedReturnUrl.isBlank()
                        ? configuredReturnUrl : requestedReturnUrl,
                "/payment/result", "支付返回地址");

        SubscriptionService.PaymentStart start = subscriptionService.createAlipayOrder(
                currentUserId(), planCode, quitUrl, returnUrl);
        return ApiResponse.ok(Map.of("orderNo", start.orderNo(), "formHtml", start.payload()));
    }

    /**
     * Query order status after sync return.
     */
    @GetMapping("/order-status")
    public ApiResponse<SubscriptionOrderView> queryOrderStatus(@RequestParam String outTradeNo) {
        return ApiResponse.ok(subscriptionService.queryAndSyncOrder(currentUserId(), outTradeNo));
    }

    private String requirePaymentUrl(String value, String expectedPath, String label) {
        try {
            URI uri = URI.create(value == null ? "" : value.trim());
            if (!sameOrigin(uri, paymentFrontendOrigin)
                    || uri.getUserInfo() != null || uri.getFragment() != null
                    || !expectedPath.equals(uri.getPath())) {
                throw new IllegalArgumentException();
            }
            return uri.toString();
        } catch (IllegalArgumentException exception) {
            throw new BusinessException(40010, label + "无效");
        }
    }

    private static URI requireOrigin(String value) {
        URI origin = URI.create(value == null ? "" : value.trim());
        if (!("http".equalsIgnoreCase(origin.getScheme()) || "https".equalsIgnoreCase(origin.getScheme()))
                || origin.getHost() == null || origin.getUserInfo() != null
                || origin.getPath() != null && !origin.getPath().isBlank() && !"/".equals(origin.getPath())
                || origin.getQuery() != null || origin.getFragment() != null) {
            throw new IllegalArgumentException("app.payment.frontend-origin 必须是有效站点来源");
        }
        return origin;
    }

    private static boolean sameOrigin(URI left, URI right) {
        return left.getScheme() != null && left.getScheme().equalsIgnoreCase(right.getScheme())
                && left.getHost() != null && left.getHost().equalsIgnoreCase(right.getHost())
                && effectivePort(left) == effectivePort(right);
    }

    private static int effectivePort(URI uri) {
        if (uri.getPort() >= 0) return uri.getPort();
        return "https".equalsIgnoreCase(uri.getScheme()) ? 443 : 80;
    }
}
