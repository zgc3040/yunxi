package com.yunxi.one.admin.platform;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SaveAnnouncementRequest {
    @NotBlank
    @Size(max = 120)
    private String title;
    @Size(max = 2000)
    private String content;
    private Boolean enabled;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public Boolean getEnabled() { return enabled; }
    public void setEnabled(Boolean enabled) { this.enabled = enabled; }
}
