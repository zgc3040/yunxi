package com.yunxi.one.auth.dto;

public class SendSmsCodeResponse {

    private final int expiresIn;
    private final int retryAfter;
    private final String debugCode;

    public SendSmsCodeResponse(int expiresIn, int retryAfter, String debugCode) {
        this.expiresIn = expiresIn;
        this.retryAfter = retryAfter;
        this.debugCode = debugCode;
    }

    public int getExpiresIn() {
        return expiresIn;
    }

    public int getRetryAfter() {
        return retryAfter;
    }

    public String getDebugCode() {
        return debugCode;
    }
}
