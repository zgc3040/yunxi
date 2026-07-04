package com.yunxi.ai.module.auth.store;

public interface CaptchaStore {

    void save(String captchaId, String captchaCode, long ttlMillis);

    boolean validate(String captchaId, String captchaCode);

    boolean validateAndRemove(String captchaId, String captchaCode);
}
