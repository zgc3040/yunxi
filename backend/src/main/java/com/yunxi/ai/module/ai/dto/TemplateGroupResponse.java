package com.yunxi.ai.module.ai.dto;

import java.util.ArrayList;
import java.util.List;

public class TemplateGroupResponse {

    private String categoryCode;
    private String categoryName;
    private List<TemplateToolResponse> tools = new ArrayList<TemplateToolResponse>();

    public String getCategoryCode() {
        return categoryCode;
    }

    public void setCategoryCode(String categoryCode) {
        this.categoryCode = categoryCode;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public List<TemplateToolResponse> getTools() {
        return tools;
    }

    public void setTools(List<TemplateToolResponse> tools) {
        this.tools = tools;
    }
}
