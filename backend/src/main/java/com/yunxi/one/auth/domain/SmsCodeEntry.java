package com.yunxi.one.auth.domain;

import com.yunxi.one.sms.SmsScene;

import java.time.OffsetDateTime;

public class SmsCodeEntry {

    private final String phone;
    private final String code;
    private final SmsScene scene;
    private final OffsetDateTime expiresAt;

    public SmsCodeEntry(String phone, String code, SmsScene scene, OffsetDateTime expiresAt) {
        this.phone = phone;
        this.code = code;
        this.scene = scene;
        this.expiresAt = expiresAt;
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

    public OffsetDateTime getExpiresAt() {
        return expiresAt;
    }

    public boolean isExpired(OffsetDateTime now) {
        return !expiresAt.isAfter(now);
    }
}
