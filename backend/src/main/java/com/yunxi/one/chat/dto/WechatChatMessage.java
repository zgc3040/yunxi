package com.yunxi.one.chat.dto;

import com.yunxi.one.chat.ChatMessageType;

public class WechatChatMessage {

    private String accountId;
    private String botToken;
    private String openid;
    private String messageId;
    private String content;
    private String contextToken;
    private ChatMessageType type = ChatMessageType.TEXT;
    private String imageUrl;
    private String imageAeskey;
    private String imageEncryptQueryParam;
    private String voiceAeskey;
    private String voiceEncryptQueryParam;
    private String videoAeskey;
    private String videoEncryptQueryParam;
    private String quotedContent;
    private String quotedImageEncryptQueryParam;
    private String quotedImageAeskey;

    public String getAccountId() { return accountId; }

    public void setAccountId(String accountId) {
        this.accountId = accountId;
    }

    public String getBotToken() {
        return botToken;
    }

    public void setBotToken(String botToken) {
        this.botToken = botToken;
    }

    public String getOpenid() {
        return openid;
    }

    public void setOpenid(String openid) {
        this.openid = openid;
    }

    public String getMessageId() {
        return messageId;
    }

    public void setMessageId(String messageId) {
        this.messageId = messageId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getContextToken() {
        return contextToken;
    }

    public void setContextToken(String contextToken) {
        this.contextToken = contextToken;
    }

    public ChatMessageType getType() {
        return type;
    }

    public void setType(ChatMessageType type) {
        this.type = type;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getImageAeskey() {
        return imageAeskey;
    }

    public void setImageAeskey(String imageAeskey) {
        this.imageAeskey = imageAeskey;
    }

    public String getImageEncryptQueryParam() {
        return imageEncryptQueryParam;
    }

    public void setImageEncryptQueryParam(String imageEncryptQueryParam) {
        this.imageEncryptQueryParam = imageEncryptQueryParam;
    }

    public String getVoiceAeskey() {
        return voiceAeskey;
    }

    public void setVoiceAeskey(String voiceAeskey) {
        this.voiceAeskey = voiceAeskey;
    }

    public String getVoiceEncryptQueryParam() {
        return voiceEncryptQueryParam;
    }

    public void setVoiceEncryptQueryParam(String voiceEncryptQueryParam) {
        this.voiceEncryptQueryParam = voiceEncryptQueryParam;
    }

    public String getVideoAeskey() {
        return videoAeskey;
    }

    public void setVideoAeskey(String videoAeskey) {
        this.videoAeskey = videoAeskey;
    }

    public String getVideoEncryptQueryParam() {
        return videoEncryptQueryParam;
    }

    public void setVideoEncryptQueryParam(String videoEncryptQueryParam) {
        this.videoEncryptQueryParam = videoEncryptQueryParam;
    }

    public String getQuotedContent() {
        return quotedContent;
    }

    public void setQuotedContent(String quotedContent) {
        this.quotedContent = quotedContent;
    }

    public String getQuotedImageEncryptQueryParam() {
        return quotedImageEncryptQueryParam;
    }

    public void setQuotedImageEncryptQueryParam(String quotedImageEncryptQueryParam) {
        this.quotedImageEncryptQueryParam = quotedImageEncryptQueryParam;
    }

    public String getQuotedImageAeskey() {
        return quotedImageAeskey;
    }

    public void setQuotedImageAeskey(String quotedImageAeskey) {
        this.quotedImageAeskey = quotedImageAeskey;
    }
}
