package com.yunxi.ai.module.payment;

import com.yunxi.ai.common.api.ApiResult;
import com.yunxi.ai.module.payment.dto.PaymentCreateRequest;
import com.yunxi.ai.module.payment.dto.PaymentCreateResponse;
import com.yunxi.ai.module.payment.dto.PaymentConfigResponse;
import com.yunxi.ai.module.payment.dto.PaymentOrderStatusResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/payment")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/orders")
    public ApiResult<PaymentCreateResponse> createOrder(@Valid @RequestBody PaymentCreateRequest request) {
        return ApiResult.ok(paymentService.createOrder(request));
    }

    @GetMapping("/config")
    public ApiResult<PaymentConfigResponse> config() {
        return ApiResult.ok(paymentService.publicConfig());
    }

    @GetMapping("/orders/{orderNo}")
    public ApiResult<PaymentOrderStatusResponse> orderStatus(@PathVariable String orderNo) {
        return ApiResult.ok(paymentService.getOrderStatus(orderNo));
    }

    @PostMapping("/orders/{orderNo}/sync")
    public ApiResult<PaymentOrderStatusResponse> syncOrderStatus(@PathVariable String orderNo) {
        return ApiResult.ok(paymentService.syncOrderStatus(orderNo));
    }

    @GetMapping(value = "/h5/placeholder", produces = "text/html;charset=UTF-8")
    public String h5Placeholder(@RequestParam String method, @RequestParam String orderNo) {
        // 安全修复：method 白名单校验 + orderNo HTML 转义，防反射型 XSS
        String normalizedMethod = method == null ? "" : method.trim().toUpperCase(Locale.ROOT);
        if (!"WECHAT".equals(normalizedMethod) && !"ALIPAY".equals(normalizedMethod)) {
            normalizedMethod = "UNKNOWN";
        }
        String safeOrderNo = escapeHtml(orderNo == null ? "" : orderNo);
        return "<!doctype html><html><head><meta charset=\"utf-8\"><title>H5支付待接入</title></head>" +
                "<body style=\"font-family:Arial,'Microsoft YaHei',sans-serif;padding:32px;\">" +
                "<h2>H5支付待接入</h2><p>支付方式：" + normalizedMethod + "</p><p>订单号：" + safeOrderNo + "</p>" +
                "<p>商户接口参数配置完成后，这里会跳转到真实支付页面。</p></body></html>";
    }

    private static String escapeHtml(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    @PostMapping("/wechat/h5/notify")
    public String wechatNotify(@RequestBody(required = false) String body) {
        return paymentService.handleWechatNotify(body);
    }

    @GetMapping(value = "/alipay/h5/pay/{orderNo}", produces = "text/html;charset=UTF-8")
    public String alipayPayPage(@PathVariable String orderNo, @RequestParam(required = false) String returnUrl) {
        return paymentService.buildAlipayPayPage(orderNo, returnUrl);
    }

    @PostMapping("/alipay/h5/notify")
    public String alipayNotify(@RequestParam Map<String, String> params) {
        return paymentService.handleAlipayNotify(params);
    }
}
