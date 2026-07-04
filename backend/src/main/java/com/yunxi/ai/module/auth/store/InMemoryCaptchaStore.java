package com.yunxi.ai.module.auth.store;

import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class InMemoryCaptchaStore implements CaptchaStore {

    private final Map<String, CaptchaEntry> store = new ConcurrentHashMap<String, CaptchaEntry>();

    @Override
    public void save(String captchaId, String captchaCode, long ttlMillis) {
        String normalizedCode = normalize(captchaCode);
        store.put(captchaId, new CaptchaEntry(normalizedCode, System.currentTimeMillis() + ttlMillis));
    }

    @Override
    public boolean validate(String captchaId, String captchaCode) {
        if (captchaId == null || captchaCode == null) {
            return false;
        }

        CaptchaEntry entry = store.get(captchaId);
        if (entry == null) {
            return false;
        }
        if (entry.isExpired()) {
            store.remove(captchaId);
            return false;
        }

        return entry.getCode().equals(normalize(captchaCode));
    }

    @Override
    public boolean validateAndRemove(String captchaId, String captchaCode) {
        if (captchaId == null || captchaCode == null) {
            return false;
        }

        CaptchaEntry entry = store.remove(captchaId);
        if (entry == null || entry.isExpired()) {
            return false;
        }

        return entry.getCode().equals(normalize(captchaCode));
    }

    private String normalize(String code) {
        return code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
    }

    private static class CaptchaEntry {
        private final String code;
        private final long expiresAt;

        CaptchaEntry(String code, long expiresAt) {
            this.code = code;
            this.expiresAt = expiresAt;
        }

        String getCode() {
            return code;
        }

        boolean isExpired() {
            return System.currentTimeMillis() > expiresAt;
        }
    }
}
