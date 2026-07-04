package com.yunxi.ai.module.system.dto;

public class ContentPageResponse {

    private String code;
    private String title;
    private String content;

    public ContentPageResponse() {
    }

    public ContentPageResponse(String code, String title, String content) {
        this.code = code;
        this.title = title;
        this.content = content;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
