package com.yunxi.one.sms;

public class SmsSendResult {
    private final boolean success;
    private final String provider;
    private final String requestId;
    private final String bizId;
    private final String message;
    private final String debugCode;

    public SmsSendResult(boolean success, String provider, String requestId, String bizId, String message,
                         String debugCode) {
        this.success = success;
        this.provider = provider;
        this.requestId = requestId;
        this.bizId = bizId;
        this.message = message;
        this.debugCode = debugCode;
    }

    public static SmsSendResult success(String provider, String requestId, String bizId, String message) {
        return new SmsSendResult(true, provider, requestId, bizId, message, null);
    }

    public static SmsSendResult success(String provider, String requestId, String bizId, String message,
                                        String debugCode) {
        return new SmsSendResult(true, provider, requestId, bizId, message, debugCode);
    }

    public static SmsSendResult mock(String code) {
        return new SmsSendResult(true, "mock", null, null, "MOCK_SENT", code);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getProvider() {
        return provider;
    }

    public String getRequestId() {
        return requestId;
    }

    public String getBizId() {
        return bizId;
    }

    public String getMessage() {
        return message;
    }

    public String getDebugCode() {
        return debugCode;
    }
}
