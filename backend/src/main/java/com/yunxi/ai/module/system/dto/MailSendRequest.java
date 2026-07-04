package com.yunxi.ai.module.system.dto;

public class MailSendRequest {

    private String targetType;
    private String singleEmails;
    private String subject;
    private String content;

    public String getTargetType() {
        return targetType;
    }

    public void setTargetType(String targetType) {
        this.targetType = targetType;
    }

    public String getSingleEmails() {
        return singleEmails;
    }

    public void setSingleEmails(String singleEmails) {
        this.singleEmails = singleEmails;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
