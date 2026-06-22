package com.yunxi.one.sms;

public interface SmsClient {
    String provider();

    SmsSendResult sendCode(SmsSendRequest request, SmsProviderConfig config);

    boolean verifyCode(String phone, String code, SmsScene scene, SmsProviderConfig config);
}
