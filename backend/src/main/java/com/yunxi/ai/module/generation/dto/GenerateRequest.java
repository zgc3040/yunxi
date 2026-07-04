package com.yunxi.ai.module.generation.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.LinkedHashMap;
import java.util.Map;

public class GenerateRequest {

    @NotBlank(message = "工具编码不能为空")
    private String toolCode;

    @NotNull(message = "输入内容不能为空")
    private Map<String, Object> input = new LinkedHashMap<String, Object>();

    public String getToolCode() {
        return toolCode;
    }

    public void setToolCode(String toolCode) {
        this.toolCode = toolCode;
    }

    public Map<String, Object> getInput() {
        return input;
    }

    public void setInput(Map<String, Object> input) {
        this.input = input;
    }
}
