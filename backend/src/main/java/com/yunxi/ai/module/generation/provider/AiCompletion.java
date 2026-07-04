package com.yunxi.ai.module.generation.provider;

public class AiCompletion {

    private final String content;
    private final String modelName;
    private final int tokenUsage;

    public AiCompletion(String content, String modelName, int tokenUsage) {
        this.content = content;
        this.modelName = modelName;
        this.tokenUsage = tokenUsage;
    }

    public String getContent() {
        return content;
    }

    public String getModelName() {
        return modelName;
    }

    public int getTokenUsage() {
        return tokenUsage;
    }
}
