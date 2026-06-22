package com.yunxi.one.sms;

import com.aliyun.dypnsapi20170525.Client;
import com.aliyun.dypnsapi20170525.models.CheckSmsVerifyCodeRequest;
import com.aliyun.dypnsapi20170525.models.CheckSmsVerifyCodeResponse;
import com.aliyun.dypnsapi20170525.models.CheckSmsVerifyCodeResponseBody;
import com.aliyun.dypnsapi20170525.models.SendSmsVerifyCodeResponse;
import com.aliyun.dypnsapi20170525.models.SendSmsVerifyCodeResponseBody;
import com.aliyun.teaopenapi.models.Config;
import com.yunxi.one.common.api.BusinessException;
import static com.yunxi.one.common.util.StringUtils.safe;
import org.springframework.stereotype.Component;

@Component
public class AliyunSmsClient implements SmsClient {
    private static final String CODE_PLACEHOLDER = "##code##";

    @Override
    public String provider() {
        return "aliyun";
    }

    @Override
    public SmsSendResult sendCode(SmsSendRequest request, SmsProviderConfig config) {
        require(config.getAccessKeyId(), "AccessKey ID 未配置");
        require(config.getAccessKeySecret(), "AccessKey Secret 未配置");
        require(config.getSignName(), "短信认证签名未配置");
        require(config.getTemplateCode(), "短信认证模板未配置");
        try {
            Client client = createClient(config);
            com.aliyun.dypnsapi20170525.models.SendSmsVerifyCodeRequest sendRequest =
                    new com.aliyun.dypnsapi20170525.models.SendSmsVerifyCodeRequest()
                            .setPhoneNumber(request.getPhone())
                            .setSignName(config.getSignName())
                            .setTemplateCode(config.getTemplateCode())
                            .setTemplateParam(templateParam(config))
                            .setCountryCode(config.getCountryCode())
                            .setCodeLength((long) config.getCodeLength())
                            .setCodeType(1L)
                            .setValidTime((long) config.getExpireSeconds())
                            .setInterval((long) config.getIntervalSeconds())
                            .setDuplicatePolicy(1L);
            if (config.getSchemeName() != null && !config.getSchemeName().isBlank()) {
                sendRequest.setSchemeName(config.getSchemeName());
            }
            SendSmsVerifyCodeResponse response = client.sendSmsVerifyCode(sendRequest);
            SendSmsVerifyCodeResponseBody body = response.getBody();
            if (body == null || !Boolean.TRUE.equals(body.getSuccess()) || !"OK".equalsIgnoreCase(body.getCode())) {
                throwSendException(body);
                String message = body == null ? "短信认证发送失败" : body.getMessage();
                throw new BusinessException(50230, safe(message, "短信认证发送失败"));
            }
            SendSmsVerifyCodeResponseBody.SendSmsVerifyCodeResponseBodyModel model = body.getModel();
            return SmsSendResult.success(provider(), body.getRequestId(), model == null ? null : model.getBizId(),
                    body.getMessage(), model == null ? null : model.getVerifyCode());
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException(50231, "阿里云短信认证发送异常：" + exception.getMessage());
        }
    }

    @Override
    public boolean verifyCode(String phone, String code, SmsScene scene, SmsProviderConfig config) {
        require(config.getAccessKeyId(), "AccessKey ID 未配置");
        require(config.getAccessKeySecret(), "AccessKey Secret 未配置");
        try {
            Client client = createClient(config);
            CheckSmsVerifyCodeRequest request = new CheckSmsVerifyCodeRequest()
                    .setPhoneNumber(phone)
                    .setVerifyCode(code)
                    .setCountryCode(config.getCountryCode())
                    .setCaseAuthPolicy(2L);
            if (config.getSchemeName() != null && !config.getSchemeName().isBlank()) {
                request.setSchemeName(config.getSchemeName());
            }
            CheckSmsVerifyCodeResponse response = client.checkSmsVerifyCode(request);
            CheckSmsVerifyCodeResponseBody body = response.getBody();
            if (body == null || !Boolean.TRUE.equals(body.getSuccess()) || !"OK".equalsIgnoreCase(body.getCode())) {
                String message = body == null ? "短信验证码核验失败" : body.getMessage();
                if (isVerifyFailed(message)) {
                    return false;
                }
                throw new BusinessException(50232, safe(message, "短信验证码核验失败"));
            }
            CheckSmsVerifyCodeResponseBody.CheckSmsVerifyCodeResponseBodyModel model = body.getModel();
            return model != null && "PASS".equalsIgnoreCase(model.getVerifyResult());
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            if (isVerifyFailed(exception.getMessage())) {
                return false;
            }
            throw new BusinessException(50233, "阿里云短信验证码核验异常：" + exception.getMessage());
        }
    }

    private Client createClient(SmsProviderConfig config) throws Exception {
        Config aliyunConfig = new Config()
                .setAccessKeyId(config.getAccessKeyId())
                .setAccessKeySecret(config.getAccessKeySecret());
        aliyunConfig.endpoint = normalizeEndpoint(config.getEndpoint());
        return new Client(aliyunConfig);
    }

    private static String templateParam(SmsProviderConfig config) {
        int minutes = Math.max(1, config.getExpireSeconds() / 60);
        return "{\"code\":\"" + CODE_PLACEHOLDER + "\",\"min\":\"" + minutes + "\"}";
    }

    private static void throwSendException(SendSmsVerifyCodeResponseBody body) {
        if (body == null) {
            throw new BusinessException(50230, "短信认证发送失败");
        }
        String code = body.getCode();
        String message = safe(body.getMessage(), "短信认证发送失败");
        if ("FREQUENCY_FAIL".equalsIgnoreCase(code) || message.toLowerCase().contains("frequency")) {
            throw new BusinessException(40013, "验证码发送过于频繁，请稍后再试");
        }
        if ("BUSINESS_LIMIT_CONTROL".equalsIgnoreCase(code)) {
            throw new BusinessException(40014, "今日验证码发送次数已达上限");
        }
        if ("MOBILE_NUMBER_ILLEGAL".equalsIgnoreCase(code)) {
            throw new BusinessException(40010, "手机号格式错误");
        }
        throw new BusinessException(50230, message);
    }

    private static String normalizeEndpoint(String endpoint) {
        if (endpoint == null || endpoint.isBlank()) {
            return "dypnsapi.aliyuncs.com";
        }
        return endpoint.trim()
                .replace("https://", "")
                .replace("http://", "")
                .replaceAll("/+$", "");
    }

    private static void require(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(40086, message);
        }
    }

    private static boolean isVerifyFailed(String message) {
        if (message == null || message.isBlank()) {
            return false;
        }
        String lowerMessage = message.toLowerCase();
        return message.contains("验证失败")
                || message.contains("验证码错误")
                || lowerMessage.contains("verify failed")
                || lowerMessage.contains("verification failed");
    }
}
