package com.yunxi.ai.module.system.dto;

import javax.validation.constraints.NotBlank;

public class ContentPageSaveRequest {

    @NotBlank(message = "标题不能为空")
    private String title;

    private String content;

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
