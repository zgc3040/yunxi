package com.yunxi.ai.module.generation.dto;

public class GenerateResponse {

    private Long recordId;
    private String content;

    public GenerateResponse() {
    }

    public GenerateResponse(Long recordId, String content) {
        this.recordId = recordId;
        this.content = content;
    }

    public Long getRecordId() {
        return recordId;
    }

    public void setRecordId(Long recordId) {
        this.recordId = recordId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
