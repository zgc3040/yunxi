package com.yunxi.ai.module.system.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public class FeedbackSubmitRequest {

    @NotBlank(message = "反馈类型不能为空")
    private String feedbackType;

    @NotBlank(message = "反馈内容不能为空")
    @Size(max = 1000, message = "反馈内容不能超过1000字")
    private String content;

    @Size(max = 100, message = "联系方式不能超过100字")
    private String contact;

    public String getFeedbackType() {
        return feedbackType;
    }

    public void setFeedbackType(String feedbackType) {
        this.feedbackType = feedbackType;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getContact() {
        return contact;
    }

    public void setContact(String contact) {
        this.contact = contact;
    }
}
