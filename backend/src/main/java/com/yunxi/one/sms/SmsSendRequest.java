package com.yunxi.one.sms;

public class SmsSendRequest {
    private final String phone;
    private final String code;
    private final SmsScene scene;

    public SmsSendRequest(String phone, String code, SmsScene scene) {
        this.phone = phone;
        this.code = code;
        this.scene = scene;
    }

    public String getPhone() {
        return phone;
    }

    public String getCode() {
        return code;
    }

    public SmsScene getScene() {
        return scene;
    }
}
