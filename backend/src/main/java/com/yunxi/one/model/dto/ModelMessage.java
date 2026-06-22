package com.yunxi.one.model.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class ModelMessage {

    private String role;
    private Object content;

    public ModelMessage() {
    }

    public ModelMessage(String role, String content) {
        this.role = role;
        this.content = content;
    }

    public ModelMessage(String role, List<Map<String, Object>> content) {
        this.role = role;
        this.content = content;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Object getContent() {
        return content;
    }

    public void setContent(Object content) {
        this.content = content;
    }
}
