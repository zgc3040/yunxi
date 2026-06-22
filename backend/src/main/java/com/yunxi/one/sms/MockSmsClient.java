package com.yunxi.one.sms;

import org.springframework.stereotype.Component;

@Component
public class MockSmsClient implements SmsClient {
    @Override
    public String provider() {
        return "mock";
    }

    @Override
    public SmsSendResult sendCode(SmsSendRequest request, SmsProviderConfig config) {
        return SmsSendResult.mock(request.getCode());
    }

    @Override
    public boolean verifyCode(String phone, String code, SmsScene scene, SmsProviderConfig config) {
        return "123456".equals(code);
    }
}
