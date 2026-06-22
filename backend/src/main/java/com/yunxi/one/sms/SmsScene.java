package com.yunxi.one.sms;

public enum SmsScene {
    LOGIN_REGISTER("loginTemplateCode"),
    CHANGE_PHONE("changePhoneTemplateCode"),
    RESET_PASSWORD("resetPasswordTemplateCode"),
    BIND_NEW_PHONE("bindNewPhoneTemplateCode"),
    VERIFY_BIND_PHONE("verifyBindPhoneTemplateCode");

    private final String templateConfigKey;

    SmsScene(String templateConfigKey) {
        this.templateConfigKey = templateConfigKey;
    }

    public String getTemplateConfigKey() {
        return templateConfigKey;
    }
}
