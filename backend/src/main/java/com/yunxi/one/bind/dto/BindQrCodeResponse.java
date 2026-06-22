package com.yunxi.one.bind.dto;

import java.time.OffsetDateTime;

public class BindQrCodeResponse {

    private final String id;
    private final String sceneId;
    private final Long roleId;
    private final String channel;
    private final String providerSessionId;
    private final String qrCodeText;
    private final String status;
    private final String qrCodeUrl;
    private final String botQrCodeUrl;
    private final String bindingCode;
    private final String bindMessage;
    private final int expiresInSeconds;
    private final int pollIntervalSeconds;
    private final OffsetDateTime expiresAt;

    public BindQrCodeResponse(String sceneId, Long roleId, String channel, String providerSessionId,
                              String qrCodeText, String status, String qrCodeUrl, String botQrCodeUrl,
                              String bindingCode, String bindMessage, int expiresInSeconds,
                              int pollIntervalSeconds, OffsetDateTime expiresAt) {
        this.id = sceneId;
        this.sceneId = sceneId;
        this.roleId = roleId;
        this.channel = channel;
        this.providerSessionId = providerSessionId;
        this.qrCodeText = qrCodeText;
        this.status = status;
        this.qrCodeUrl = qrCodeUrl;
        this.botQrCodeUrl = botQrCodeUrl;
        this.bindingCode = bindingCode;
        this.bindMessage = bindMessage;
        this.expiresInSeconds = expiresInSeconds;
        this.pollIntervalSeconds = pollIntervalSeconds;
        this.expiresAt = expiresAt;
    }

    public String getId() {
        return id;
    }

    public String getSceneId() {
        return sceneId;
    }

    public Long getRoleId() {
        return roleId;
    }

    public String getChannel() {
        return channel;
    }

    public String getProviderSessionId() {
        return providerSessionId;
    }

    public String getQrCodeText() {
        return qrCodeText;
    }

    public String getStatus() {
        return status;
    }

    public String getQrCodeUrl() {
        return qrCodeUrl;
    }

    public String getBotQrCodeUrl() {
        return botQrCodeUrl;
    }

    public String getBindingCode() {
        return bindingCode;
    }

    public String getBindMessage() {
        return bindMessage;
    }

    public int getExpiresInSeconds() {
        return expiresInSeconds;
    }

    public int getPollIntervalSeconds() {
        return pollIntervalSeconds;
    }

    public OffsetDateTime getExpiresAt() {
        return expiresAt;
    }
}
