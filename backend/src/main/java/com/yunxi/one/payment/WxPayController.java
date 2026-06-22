package com.yunxi.one.payment;

import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.api.BusinessException;
import com.yunxi.one.common.security.UserContextHolder;
import com.yunxi.one.subscription.SubscriptionService;
import com.yunxi.one.subscription.dto.SubscriptionOrderView;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/user/payment/wxpay")
public class WxPayController {

    private final WxPayService wxPayService;
    private final SubscriptionService subscriptionService;

    public WxPayController(WxPayService wxPayService, SubscriptionService subscriptionService) {
        this.wxPayService = wxPayService;
        this.subscriptionService = subscriptionService;
    }

    private Long currentUserId() {
        return UserContextHolder.get()
                .map(u -> u.getUserId())
                .orElseThrow(() -> new BusinessException(40001, "未登录"));
    }

    /**
     * Create WeChat Pay H5 order, return h5_url for redirect.
     */
    @PostMapping("/create")
    public ApiResponse<Map<String, String>> createPayment(@RequestBody Map<String, String> body,
                                                           HttpServletRequest request) {
        String planCode = body.get("planCode");
        if (planCode == null || planCode.isBlank()) {
            throw new BusinessException(40010, "套餐不能为空");
        }

        Long userId = currentUserId();
        String clientIp = getClientIp(request);
        String userAgent = request.getHeader("User-Agent");

        SubscriptionService.PaymentStart start = subscriptionService.createWxPayOrder(
                userId, planCode, clientIp, userAgent);
        return ApiResponse.ok(Map.of("orderNo", start.orderNo(), "h5Url", start.payload()));
    }

    /**
     * Query order status.
     */
    @GetMapping("/order-status")
    public ApiResponse<SubscriptionOrderView> queryOrderStatus(@RequestParam String outTradeNo) {
        return ApiResponse.ok(subscriptionService.queryAndSyncWxOrder(currentUserId(), outTradeNo));
    }

    private String getClientIp(HttpServletRequest request) {
        // 使用 nginx 解析后的 RemoteAddr，避免客户端伪造 X-Forwarded-For
        String ip = request.getRemoteAddr();
        if (ip == null || ip.isBlank() || "127.0.0.1".equals(ip) || "0:0:0:0:0:0:0:1".equals(ip)) {
            throw new BusinessException(40010, "无法获取客户端IP，请通过公网访问");
        }
        return ip;
    }
}
