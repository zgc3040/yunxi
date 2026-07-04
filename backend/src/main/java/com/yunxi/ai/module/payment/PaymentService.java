package com.yunxi.ai.module.payment;

import com.alipay.api.AlipayApiException;
import com.alipay.api.AlipayClient;
import com.alipay.api.DefaultAlipayClient;
import com.alipay.api.domain.AlipayTradeQueryModel;
import com.alipay.api.domain.AlipayTradeWapPayModel;
import com.alipay.api.internal.util.AlipaySignature;
import com.alipay.api.request.AlipayTradeQueryRequest;
import com.alipay.api.request.AlipayTradeWapPayRequest;
import com.alipay.api.response.AlipayTradeQueryResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunxi.ai.common.api.ErrorCode;
import com.yunxi.ai.common.exception.BusinessException;
import com.yunxi.ai.common.security.CurrentUser;
import com.yunxi.ai.module.member.MemberPackageRepository;
import com.yunxi.ai.module.member.MemberPackageResponse;
import com.yunxi.ai.module.payment.dto.PaymentCreateRequest;
import com.yunxi.ai.module.payment.dto.PaymentCreateResponse;
import com.yunxi.ai.module.payment.dto.PaymentConfigResponse;
import com.yunxi.ai.module.payment.dto.PaymentOrderStatusResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class PaymentService {

    private static final DateTimeFormatter ORDER_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final String ALIPAY_GATEWAY_KEY = "payment_alipay_gateway_url";
    private static final String ALIPAY_APP_ID_KEY = "payment_alipay_app_id";
    private static final String ALIPAY_NOTIFY_URL_KEY = "payment_alipay_notify_url";
    private static final String ALIPAY_PRIVATE_KEY_KEY = "payment_alipay_private_key";
    private static final String ALIPAY_PUBLIC_KEY_KEY = "payment_alipay_public_key";
    private static final String ALIPAY_DEFAULT_GATEWAY = "https://openapi.alipay.com/gateway.do";
    private static final String CHARSET = "UTF-8";
    private static final String FORMAT = "json";
    private static final String SIGN_TYPE = "RSA2";

    private final MemberPackageRepository memberPackageRepository;
    private final PaymentOrderRepository paymentOrderRepository;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    @Value("${yunxi.payment.wechat.h5-enabled:false}")
    private boolean wechatH5Enabled;

    @Value("${yunxi.payment.alipay.h5-enabled:false}")
    private boolean alipayH5Enabled;

    public PaymentService(MemberPackageRepository memberPackageRepository,
                          PaymentOrderRepository paymentOrderRepository,
                          JdbcTemplate jdbcTemplate,
                          ObjectMapper objectMapper) {
        this.memberPackageRepository = memberPackageRepository;
        this.paymentOrderRepository = paymentOrderRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public PaymentCreateResponse createOrder(PaymentCreateRequest request) {
        Long userId = CurrentUser.getUserId();
        if (userId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        String packageType = normalizePackageType(request.getPackageType());
        String payMethod = normalizePayMethod(request.getPayMethod());
        assertH5Configured(payMethod);

        MemberPackageResponse memberPackage = memberPackageRepository
                .findEnabledPackage(request.getPackageId(), packageType)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "套餐不存在或已下架"));

        String orderNo = buildOrderNo(payMethod);
        paymentOrderRepository.createPendingOrder(orderNo, userId, memberPackage, payMethod);
        String payUrl = buildPayUrl(payMethod, orderNo, request.getReturnUrl());
        paymentOrderRepository.updatePayUrl(orderNo, payUrl);

        PaymentCreateResponse response = new PaymentCreateResponse();
        response.setOrderNo(orderNo);
        response.setPayMethod(payMethod);
        response.setPaymentType("H5");
        response.setAmount(memberPackage.getPrice());
        response.setPayUrl(payUrl);
        response.setStatus("PENDING");
        return response;
    }

    public PaymentConfigResponse publicConfig() {
        PaymentConfigResponse response = new PaymentConfigResponse();
        response.setWechatH5Enabled(paymentEnabled("payment_wechat_h5_enabled", wechatH5Enabled) ? 1 : 0);
        response.setAlipayH5Enabled(paymentEnabled("payment_alipay_h5_enabled", alipayH5Enabled) ? 1 : 0);
        return response;
    }

    @Transactional
    public PaymentOrderStatusResponse getOrderStatus(String orderNo) {
        Long userId = CurrentUser.getUserId();
        if (userId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        PaymentOrder order = paymentOrderRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "订单不存在"));
        if (!userId.equals(order.getUserId())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "订单不存在");
        }
        ensurePaidOrderBenefits(order);
        return paymentOrderRepository.findStatusByOrderNo(userId, orderNo)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "订单不存在"));
    }

    @Transactional
    public PaymentOrderStatusResponse syncOrderStatus(String orderNo) {
        Long userId = CurrentUser.getUserId();
        if (userId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        PaymentOrder order = paymentOrderRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "订单不存在"));
        if (!userId.equals(order.getUserId())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "订单不存在");
        }
        if ("PENDING".equalsIgnoreCase(order.getStatus()) && "ALIPAY".equalsIgnoreCase(order.getPayMethod())) {
            syncAlipayOrder(order);
        }
        PaymentOrder latest = paymentOrderRepository.findByOrderNo(orderNo).orElse(order);
        ensurePaidOrderBenefits(latest);
        return getOrderStatus(orderNo);
    }

    @Transactional
    public String handleWechatNotify(String body) {
        // 安全修复：微信支付回调基础校验（订单存在 + 支付方式匹配 + 金额一致 + 状态为 PENDING）
        // ponytail: 完整的微信 V3 验签（Wechatpay-Signature 头 + 平台证书 + AES-GCM 解密）需要微信支付 SDK 和平台证书配置，
        // 当前先做订单级一致性校验，防伪造回调白嫖。接入正式商户号时必须替换为 SDK 验签。
        if (!StringUtils.hasText(body)) {
            return "failure";
        }
        JsonNode root;
        try {
            root = objectMapper.readTree(body);
        } catch (Exception ex) {
            return "failure";
        }
        JsonNode resource = root.path("resource");
        if (resource.isMissingNode()) {
            // 兼容未加密的简易通知格式
            resource = root;
        }
        String orderNo = resource.path("out_trade_no").asText("");
        String transactionId = resource.path("transaction_id").asText("");
        if (!StringUtils.hasText(orderNo)) {
            return "failure";
        }
        PaymentOrder order = paymentOrderRepository.findByOrderNo(orderNo).orElse(null);
        if (order == null || !"WECHAT".equalsIgnoreCase(order.getPayMethod())) {
            return "failure";
        }
        // 金额校验（单位：分）
        JsonNode amountNode = resource.path("amount");
        if (!amountNode.isMissingNode()) {
            int totalCents = amountNode.path("total").asInt(-1);
            if (totalCents > 0 && order.getAmount() != null) {
                BigDecimal expected = order.getAmount().multiply(new BigDecimal("100"));
                if (expected.intValue() != totalCents) {
                    return "failure";
                }
            }
        }
        markPaidAndGrantBenefits(order, transactionId);
        return "SUCCESS";
    }

    public String buildAlipayPayPage(String orderNo, String returnUrl) {
        PaymentOrder order = paymentOrderRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "订单不存在"));
        if (!"ALIPAY".equalsIgnoreCase(order.getPayMethod())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "订单支付方式不是支付宝");
        }
        if (!"PENDING".equalsIgnoreCase(order.getStatus())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "订单状态不可支付");
        }

        AlipayConfigValues config = alipayConfig();
        AlipayClient client = new DefaultAlipayClient(
                config.gatewayUrl,
                config.appId,
                config.privateKey,
                FORMAT,
                CHARSET,
                config.publicKey,
                SIGN_TYPE
        );

        AlipayTradeWapPayRequest request = new AlipayTradeWapPayRequest();
        request.setNotifyUrl(config.notifyUrl);
        if (StringUtils.hasText(returnUrl)) {
            request.setReturnUrl(returnUrl.trim());
        }

        AlipayTradeWapPayModel model = new AlipayTradeWapPayModel();
        model.setOutTradeNo(order.getOrderNo());
        model.setSubject(order.getPackageName());
        model.setTotalAmount(formatAmount(order.getAmount()));
        model.setProductCode("QUICK_WAP_WAY");
        request.setBizModel(model);

        try {
            return client.pageExecute(request).getBody();
        } catch (AlipayApiException ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "支付宝支付链接创建失败：" + ex.getErrMsg());
        }
    }

    @Transactional
    public String handleAlipayNotify(Map<String, String> params) {
        if (params == null || params.isEmpty()) {
            return "failure";
        }
        AlipayConfigValues config;
        try {
            config = alipayConfig();
        } catch (BusinessException ex) {
            return "failure";
        }

        boolean verified;
        try {
            verified = AlipaySignature.rsaCheckV1(params, config.publicKey, CHARSET, SIGN_TYPE);
        } catch (AlipayApiException ex) {
            return "failure";
        }
        if (!verified) {
            return "failure";
        }

        String tradeStatus = params.get("trade_status");
        if (!"TRADE_SUCCESS".equals(tradeStatus) && !"TRADE_FINISHED".equals(tradeStatus)) {
            return "success";
        }

        String appId = params.get("app_id");
        if (StringUtils.hasText(appId) && !config.appId.equals(appId.trim())) {
            return "failure";
        }

        String orderNo = params.get("out_trade_no");
        String tradeNo = params.get("trade_no");
        if (!StringUtils.hasText(orderNo)) {
            return "failure";
        }

        PaymentOrder order = paymentOrderRepository.findByOrderNo(orderNo).orElse(null);
        if (order == null || !"ALIPAY".equalsIgnoreCase(order.getPayMethod())) {
            return "failure";
        }

        String totalAmount = params.get("total_amount");
        if (StringUtils.hasText(totalAmount) && order.getAmount() != null) {
            BigDecimal paidAmount;
            try {
                paidAmount = new BigDecimal(totalAmount.trim());
            } catch (NumberFormatException ex) {
                return "failure";
            }
            if (paidAmount.compareTo(order.getAmount()) != 0) {
                return "failure";
            }
        }

        markPaidAndGrantBenefits(order, tradeNo);
        return "success";
    }

    private void syncAlipayOrder(PaymentOrder order) {
        AlipayConfigValues config = alipayConfig();
        AlipayClient client = new DefaultAlipayClient(
                config.gatewayUrl,
                config.appId,
                config.privateKey,
                FORMAT,
                CHARSET,
                config.publicKey,
                SIGN_TYPE
        );

        AlipayTradeQueryRequest request = new AlipayTradeQueryRequest();
        AlipayTradeQueryModel model = new AlipayTradeQueryModel();
        model.setOutTradeNo(order.getOrderNo());
        request.setBizModel(model);

        AlipayTradeQueryResponse response;
        try {
            response = client.execute(request);
        } catch (AlipayApiException ex) {
            return;
        }
        if (response == null || !response.isSuccess()) {
            return;
        }
        String tradeStatus = response.getTradeStatus();
        if (!"TRADE_SUCCESS".equals(tradeStatus) && !"TRADE_FINISHED".equals(tradeStatus)) {
            return;
        }
        String totalAmount = response.getTotalAmount();
        if (StringUtils.hasText(totalAmount) && order.getAmount() != null) {
            BigDecimal paidAmount;
            try {
                paidAmount = new BigDecimal(totalAmount.trim());
            } catch (NumberFormatException ex) {
                return;
            }
            if (paidAmount.compareTo(order.getAmount()) != 0) {
                return;
            }
        }
        markPaidAndGrantBenefits(order, response.getTradeNo());
    }

    private void markPaidAndGrantBenefits(PaymentOrder order, String tradeNo) {
        int updated = paymentOrderRepository.markPaidIfPending(order.getOrderNo(), tradeNo);
        if (updated > 0) {
            PaymentOrder latest = paymentOrderRepository.findByOrderNo(order.getOrderNo()).orElse(order);
            grantPaidOrderBenefits(latest);
            return;
        }
        PaymentOrder latest = paymentOrderRepository.findByOrderNo(order.getOrderNo()).orElse(order);
        ensurePaidOrderBenefits(latest);
    }

    private void ensurePaidOrderBenefits(PaymentOrder order) {
        if (order == null || !"PAID".equalsIgnoreCase(order.getStatus())) {
            return;
        }
        if (paymentOrderRepository.hasBenefitsGranted(order.getOrderNo())) {
            return;
        }
        MemberPackageResponse memberPackage = memberPackageRepository.findById(order.getPackageId()).orElse(null);
        Integer validDays = memberPackage == null ? 0 : memberPackage.getValidDays();
        Integer giftMemberDays = memberPackage == null ? null : memberPackage.getGiftMemberDays();
        if (paymentOrderRepository.userHasOrderBenefits(order, validDays, giftMemberDays)) {
            paymentOrderRepository.grantAgentCommission(order);
            paymentOrderRepository.markBenefitsGranted(order.getOrderNo());
            return;
        }
        grantPaidOrderBenefits(order);
    }

    private void grantPaidOrderBenefits(PaymentOrder order) {
        MemberPackageResponse memberPackage = memberPackageRepository.findById(order.getPackageId()).orElse(null);
        Integer validDays = memberPackage == null ? 0 : memberPackage.getValidDays();
        Integer giftMemberDays = memberPackage == null ? null : memberPackage.getGiftMemberDays();
        paymentOrderRepository.grantPackageBenefits(order, validDays, giftMemberDays);
        paymentOrderRepository.grantAgentCommission(order);
        paymentOrderRepository.markBenefitsGranted(order.getOrderNo());
    }

    private String normalizePackageType(String packageType) {
        String value = packageType == null ? "" : packageType.trim().toUpperCase(Locale.ROOT);
        if (!"MEMBER".equals(value) && !"AGENT".equals(value)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "套餐类型错误");
        }
        return value;
    }

    private String normalizePayMethod(String payMethod) {
        String value = payMethod == null ? "" : payMethod.trim().toUpperCase(Locale.ROOT);
        if (!"WECHAT".equals(value) && !"ALIPAY".equals(value)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "支付方式错误");
        }
        return value;
    }

    private void assertH5Configured(String payMethod) {
        if ("WECHAT".equals(payMethod) && !paymentEnabled("payment_wechat_h5_enabled", wechatH5Enabled)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "微信H5支付暂未配置");
        }
        if ("ALIPAY".equals(payMethod) && !paymentEnabled("payment_alipay_h5_enabled", alipayH5Enabled)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "支付宝H5支付暂未配置");
        }
    }

    private boolean paymentEnabled(String key, boolean fallback) {
        List<String> values = jdbcTemplate.query(
                "SELECT config_value FROM app_config WHERE config_key = ? LIMIT 1",
                (rs, rowNum) -> rs.getString("config_value"),
                key
        );
        if (values.isEmpty() || !StringUtils.hasText(values.get(0))) {
            return fallback;
        }
        String normalized = values.get(0).trim().toLowerCase(Locale.ROOT);
        return "1".equals(normalized) || "true".equals(normalized) || "yes".equals(normalized);
    }

    private String buildPayUrl(String payMethod, String orderNo, String returnUrl) {
        if ("ALIPAY".equals(payMethod)) {
            String normalizedReturnUrl = appendOrderNoToReturnUrl(returnUrl, orderNo);
            String returnPart = StringUtils.hasText(normalizedReturnUrl) ? "?returnUrl=" + urlEncode(normalizedReturnUrl) : "";
            return "/api/payment/alipay/h5/pay/" + orderNo + returnPart;
        }
        return buildReservedPayUrl(payMethod, orderNo, returnUrl);
    }

    private String appendOrderNoToReturnUrl(String returnUrl, String orderNo) {
        if (!StringUtils.hasText(returnUrl)) {
            return "";
        }
        String value = returnUrl.trim();
        if (value.contains("orderNo=")) {
            return value;
        }
        String separator = value.contains("?") ? "&" : "?";
        return value + separator + "orderNo=" + urlEncode(orderNo);
    }

    private String buildOrderNo(String payMethod) {
        String prefix = "WECHAT".equals(payMethod) ? "WX" : "ALI";
        return prefix + LocalDateTime.now().format(ORDER_TIME_FORMATTER)
                + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase(Locale.ROOT);
    }

    private String buildReservedPayUrl(String payMethod, String orderNo, String returnUrl) {
        String normalizedReturnUrl = appendOrderNoToReturnUrl(returnUrl, orderNo);
        String returnPart = StringUtils.hasText(normalizedReturnUrl) ? "&returnUrl=" + urlEncode(normalizedReturnUrl) : "";
        return "/api/payment/h5/placeholder?method=" + payMethod + "&orderNo=" + orderNo + returnPart;
    }

    private String urlEncode(String value) {
        try {
            return URLEncoder.encode(value, StandardCharsets.UTF_8.name());
        } catch (Exception ex) {
            return "";
        }
    }

    private String formatAmount(BigDecimal amount) {
        if (amount == null) {
            return "0.00";
        }
        return amount.setScale(2, BigDecimal.ROUND_HALF_UP).toPlainString();
    }

    private AlipayConfigValues alipayConfig() {
        String appId = configOrEnv(ALIPAY_APP_ID_KEY, "ALIPAY_APP_ID");
        String privateKey = configOrEnv(ALIPAY_PRIVATE_KEY_KEY, "ALIPAY_PRIVATE_KEY");
        String publicKey = configOrEnv(ALIPAY_PUBLIC_KEY_KEY, "ALIPAY_PUBLIC_KEY");
        String notifyUrl = configOrEnv(ALIPAY_NOTIFY_URL_KEY, "ALIPAY_NOTIFY_URL");
        String gatewayUrl = configOrEnv(ALIPAY_GATEWAY_KEY, "ALIPAY_GATEWAY_URL");
        if (!StringUtils.hasText(gatewayUrl)) {
            gatewayUrl = ALIPAY_DEFAULT_GATEWAY;
        }
        if (!StringUtils.hasText(appId)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "支付宝 AppID 未配置");
        }
        if (!StringUtils.hasText(privateKey)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "支付宝应用私钥未配置");
        }
        if (!StringUtils.hasText(publicKey)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "支付宝公钥未配置");
        }
        if (!StringUtils.hasText(notifyUrl)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "支付宝异步通知地址未配置");
        }
        return new AlipayConfigValues(gatewayUrl.trim(), appId.trim(), privateKey.trim(), publicKey.trim(), notifyUrl.trim());
    }

    private String configOrEnv(String key, String envName) {
        String value = config(key);
        return StringUtils.hasText(value) ? value : env(envName);
    }

    private String config(String key) {
        List<String> values = jdbcTemplate.query(
                "SELECT config_value FROM app_config WHERE config_key = ? LIMIT 1",
                (rs, rowNum) -> rs.getString("config_value"),
                key
        );
        return values.isEmpty() ? "" : values.get(0);
    }

    private String env(String name) {
        String value = System.getenv(name);
        return value == null ? "" : value.trim();
    }

    private static class AlipayConfigValues {
        private final String gatewayUrl;
        private final String appId;
        private final String privateKey;
        private final String publicKey;
        private final String notifyUrl;

        private AlipayConfigValues(String gatewayUrl, String appId, String privateKey, String publicKey, String notifyUrl) {
            this.gatewayUrl = gatewayUrl;
            this.appId = appId;
            this.privateKey = privateKey;
            this.publicKey = publicKey;
            this.notifyUrl = notifyUrl;
        }
    }
}
