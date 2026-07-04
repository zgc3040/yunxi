package com.yunxi.ai.module.generation.provider;

import com.yunxi.ai.module.ai.AiModel;
import org.springframework.stereotype.Component;

@Component
public class MockAiProvider implements AiProvider {

    @Override
    public AiCompletion chat(AiModel model, String prompt) {
        String content = mockContent(prompt);
        String modelName = model == null ? "mock-ai-provider" : model.getModelName();
        int tokenUsage = Math.max(1, (content.length()) / 2);
        return new AiCompletion(content, modelName, tokenUsage);
    }

    public AiCompletion streamChat(AiModel model, String prompt, TextChunkHandler handler) {
        String content = mockContent(prompt);
        try {
            int index = 0;
            while (index < content.length()) {
                int next = Math.min(content.length(), index + 24);
                handler.onChunk(content.substring(index, next));
                index = next;
                Thread.sleep(25L);
            }
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
        String modelName = model == null ? "mock-ai-provider" : model.getModelName();
        int tokenUsage = Math.max(1, (content.length()) / 2);
        return new AiCompletion(content, modelName, tokenUsage);
    }

    private String mockContent(String prompt) {
        String preview = prompt == null ? "" : prompt.trim();
        if (preview.length() > 160) {
            preview = preview.substring(0, 160) + "...";
        }
        return "【开发环境 Mock 生成结果】\n\n" +
                "这是根据当前工具 Prompt 生成的模拟内容，用于先跑通业务流程。接入真实大模型后，会由真实 AI 内容替换。\n\n" +
                "Prompt 摘要：\n" + preview;
    }
}
