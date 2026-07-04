package com.yunxi.ai.module.generation;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class PromptRenderer {

    private final ObjectMapper objectMapper;

    public PromptRenderer(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String render(String template, Map<String, Object> input) {
        String prompt = template == null ? "" : template;
        if (input == null || input.isEmpty()) {
            return prompt;
        }

        for (Map.Entry<String, Object> entry : input.entrySet()) {
            String placeholder = "{" + entry.getKey() + "}";
            prompt = prompt.replace(placeholder, stringify(entry.getValue()));
        }
        return prompt;
    }

    private String stringify(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof String || value instanceof Number || value instanceof Boolean) {
            return String.valueOf(value);
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            return String.valueOf(value);
        }
    }
}
