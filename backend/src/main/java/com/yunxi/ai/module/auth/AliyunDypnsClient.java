package com.yunxi.ai.module.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunxi.ai.common.api.ErrorCode;
import com.yunxi.ai.common.exception.BusinessException;
import com.yunxi.ai.module.system.dto.SmsConfigResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Base64;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.TreeMap;
import java.util.UUID;

@Component
public class AliyunDypnsClient {

    private static final String DEFAULT_DYPNS_ENDPOINT = "https://dypnsapi.aliyuncs.com/";
    private static final String DEFAULT_SMS_ENDPOINT = "https://dysmsapi.aliyuncs.com/";
    private static final String API_VERSION = "2017-05-25";
    private static final String DYPNS_SEND_ACTION = "SendSmsVerifyCode";
    private static final String SMS_SEND_ACTION = "SendSms";

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public AliyunDypnsClient(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(5000);
        requestFactory.setReadTimeout(10000);
        this.restTemplate = new RestTemplate(requestFactory);
    }

    public String sendVerifyCode(String mobile, SmsConfigResponse config, String accessKeySecret) {
        String accessKeyId = trimToEmpty(config.getAccessKeyId());
        String secret = trimToEmpty(accessKeySecret);
        if (!StringUtils.hasText(accessKeyId) || !StringUtils.hasText(secret)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "短信 AccessKey 未配置");
        }
        if (!StringUtils.hasText(config.getSignName()) || !StringUtils.hasText(config.getTemplateCode())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "短信签名或模板未配置");
        }

        int expireMinutes = Math.max(config.getCodeExpireMinutes() == null ? 5 : config.getCodeExpireMinutes(), 1);
        if (isAliyunSmsProvider(config.getProvider())) {
            return sendAliyunSms(mobile, config, secret, expireMinutes);
        }
        if (!isAliyunDypnsProvider(config.getProvider())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "短信供应商暂不支持，请在后台选择阿里云短信或阿里云号码认证");
        }

        Map<String, String> params = baseParams(accessKeyId, DYPNS_SEND_ACTION);
        params.put("CountryCode", "86");
        params.put("PhoneNumber", mobile);
        params.put("SignName", config.getSignName());
        params.put("TemplateCode", config.getTemplateCode());
        params.put("TemplateParam", templateParam(expireMinutes));
        params.put("CodeLength", "6");
        params.put("ValidTime", String.valueOf(expireMinutes * 60));
        params.put("DuplicatePolicy", "1");
        params.put("Interval", "60");
        params.put("CodeType", "1");
        params.put("ReturnVerifyCode", "true");
        params.put("AutoRetry", "1");
        params.put("OutId", UUID.randomUUID().toString().replace("-", ""));

        String url = signedUrl(endpoint(config.getEndpoint(), DEFAULT_DYPNS_ENDPOINT, "dypnsapi"), params, secret);
        try {
            String body = restTemplate.getForObject(URI.create(url), String.class);
            return parseSendResponse(body);
        } catch (RestClientResponseException ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, smsErrorMessage(ex.getResponseBodyAsString(), ex.getRawStatusCode()));
        } catch (ResourceAccessException ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "短信接口连接失败，请检查接口地址或服务器网络");
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "短信发送失败，请检查短信配置");
        }
    }

    private String sendAliyunSms(String mobile, SmsConfigResponse config, String accessKeySecret, int expireMinutes) {
        String code = String.format("%06d", new java.security.SecureRandom().nextInt(1000000));
        Map<String, String> params = baseParams(config.getAccessKeyId(), SMS_SEND_ACTION);
        params.put("PhoneNumbers", mobile);
        params.put("SignName", config.getSignName());
        params.put("TemplateCode", config.getTemplateCode());
        params.put("TemplateParam", smsTemplateParam(code, expireMinutes));
        params.put("OutId", UUID.randomUUID().toString().replace("-", ""));

        String url = signedUrl(endpoint(config.getEndpoint(), DEFAULT_SMS_ENDPOINT, "dysmsapi"), params, accessKeySecret);
        try {
            String body = restTemplate.getForObject(URI.create(url), String.class);
            parseSmsSendResponse(body);
            return code;
        } catch (RestClientResponseException ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, smsErrorMessage(ex.getResponseBodyAsString(), ex.getRawStatusCode()));
        } catch (ResourceAccessException ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "短信接口连接失败，请检查接口地址或服务器网络");
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "短信发送失败，请检查短信配置");
        }
    }

    private Map<String, String> baseParams(String accessKeyId, String action) {
        Map<String, String> params = new LinkedHashMap<String, String>();
        params.put("Format", "JSON");
        params.put("Version", API_VERSION);
        params.put("AccessKeyId", accessKeyId);
        params.put("SignatureMethod", "HMAC-SHA1");
        params.put("Timestamp", utcTimestamp());
        params.put("SignatureVersion", "1.0");
        params.put("SignatureNonce", UUID.randomUUID().toString());
        params.put("Action", action);
        return params;
    }

    private String signedUrl(String endpoint, Map<String, String> params, String accessKeySecret) {
        TreeMap<String, String> sorted = new TreeMap<String, String>(params);
        String canonicalizedQuery = canonicalizedQuery(sorted);
        String stringToSign = "GET&%2F&" + percentEncode(canonicalizedQuery.toString());
        String signature = hmacSha1(stringToSign, accessKeySecret + "&");
        sorted.put("Signature", signature);
        return endpoint + "?" + canonicalizedQuery(sorted);
    }

    private String canonicalizedQuery(Map<String, String> params) {
        StringBuilder canonicalizedQuery = new StringBuilder();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (canonicalizedQuery.length() > 0) {
                canonicalizedQuery.append("&");
            }
            canonicalizedQuery
                    .append(percentEncode(entry.getKey()))
                    .append("=")
                    .append(percentEncode(entry.getValue()));
        }
        return canonicalizedQuery.toString();
    }

    private String parseSendResponse(String body) throws Exception {
        JsonNode root = objectMapper.readTree(body);
        boolean success = root.path("Success").asBoolean(false);
        String code = root.path("Code").asText("");
        if (!success || !"OK".equalsIgnoreCase(code)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, smsErrorMessage(body, 200));
        }
        String verifyCode = root.path("Model").path("VerifyCode").asText("");
        if (!StringUtils.hasText(verifyCode)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "短信验证码发送成功但未返回验证码，请检查 ReturnVerifyCode 配置");
        }
        return verifyCode.trim();
    }

    private void parseSmsSendResponse(String body) throws Exception {
        JsonNode root = objectMapper.readTree(body);
        String code = root.path("Code").asText("");
        if (!"OK".equalsIgnoreCase(code)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, smsErrorMessage(body, 200));
        }
    }

    private String smsErrorMessage(String body, int status) {
        try {
            JsonNode root = objectMapper.readTree(body);
            String code = root.path("Code").asText("");
            String message = root.path("Message").asText("");
            if ("MOBILE_NUMBER_ILLEGAL".equalsIgnoreCase(code)) {
                return "手机号格式错误";
            }
            if ("BUSINESS_LIMIT_CONTROL".equalsIgnoreCase(code) || "FREQUENCY_FAIL".equalsIgnoreCase(code)) {
                return "短信验证码发送过于频繁，请稍后再试";
            }
            if ("FUNCTION_NOT_OPENED".equalsIgnoreCase(code)) {
                return "短信验证码功能未开通，请联系管理员";
            }
            if ("INVALID_PARAMETERS".equalsIgnoreCase(code)) {
                return "短信参数配置错误，请检查签名和模板";
            }
            String lowerCode = code == null ? "" : code.toLowerCase(Locale.ROOT);
            String lowerMessage = message == null ? "" : message.toLowerCase(Locale.ROOT);
            if (lowerCode.contains("signature") || lowerMessage.contains("signature") ||
                    lowerMessage.contains("string to sign")) {
                return "短信签名校验失败，请检查 AccessKey Secret 是否正确";
            }
            if (lowerCode.contains("accesskey") || lowerMessage.contains("accesskey")) {
                return "短信 AccessKey 配置错误，请检查 AccessKey ID 和 Secret";
            }
            if (StringUtils.hasText(message)) {
                return "短信发送失败：" + message;
            }
        } catch (Exception ignored) {
            // Fall through to generic message.
        }
        return "短信发送失败，请检查短信配置，状态码：" + status;
    }

    private String templateParam(int expireMinutes) {
        return "{\"code\":\"##code##\",\"min\":\"" + expireMinutes + "\"}";
    }

    private String smsTemplateParam(String code, int expireMinutes) {
        return "{\"code\":\"" + code + "\",\"min\":\"" + expireMinutes + "\"}";
    }

    private String endpoint(String endpoint, String defaultEndpoint, String expectedHostKeyword) {
        String value = StringUtils.hasText(endpoint) ? endpoint.trim() : defaultEndpoint;
        if (StringUtils.hasText(value) && !value.toLowerCase(Locale.ROOT).contains(expectedHostKeyword)) {
            value = defaultEndpoint;
        }
        if (!value.startsWith("http://") && !value.startsWith("https://")) {
            value = "https://" + value;
        }
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }

    private boolean isAliyunDypnsProvider(String provider) {
        if (!StringUtils.hasText(provider)) {
            return true;
        }
        String value = provider.trim().toUpperCase(Locale.ROOT);
        return "ALIYUN_DYPNS".equals(value) || "DYPNS".equals(value);
    }

    private boolean isAliyunSmsProvider(String provider) {
        if (!StringUtils.hasText(provider)) {
            return false;
        }
        String value = provider.trim().toUpperCase(Locale.ROOT);
        return "ALIYUN".equals(value) || "ALIYUN_SMS".equals(value) || "DYSMS".equals(value);
    }

    private String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private String utcTimestamp() {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        return format.format(new Date());
    }

    private String hmacSha1(String value, String key) {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA1"));
            return Base64.getEncoder().encodeToString(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "短信签名生成失败");
        }
    }

    private String percentEncode(String value) {
        try {
            return URLEncoder.encode(value == null ? "" : value, "UTF-8")
                    .replace("+", "%20")
                    .replace("*", "%2A")
                    .replace("%7E", "~");
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "短信参数编码失败");
        }
    }
}
