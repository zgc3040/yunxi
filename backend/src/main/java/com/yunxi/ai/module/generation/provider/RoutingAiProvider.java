package com.yunxi.ai.module.generation.provider;

import com.yunxi.ai.common.api.ErrorCode;
import com.yunxi.ai.common.exception.BusinessException;
import com.yunxi.ai.module.ai.AiModel;
import org.springframework.stereotype.Component;

@Component
public class RoutingAiProvider {

    private final MockAiProvider mockAiProvider;
    private final DeepSeekClient deepSeekClient;

    public RoutingAiProvider(MockAiProvider mockAiProvider, DeepSeekClient deepSeekClient) {
        this.mockAiProvider = mockAiProvider;
        this.deepSeekClient = deepSeekClient;
    }

    public AiCompletion chat(AiModel model, String prompt) {
        if (model == null) {
            throw new BusinessException(ErrorCode.AI_GENERATE_FAILED, "AI 模型未配置");
        }
        if ("MOCK".equalsIgnoreCase(model.getProvider())) {
            return mockAiProvider.chat(model, prompt);
        }
        return deepSeekClient.chat(model, prompt);
    }

    public AiCompletion streamChat(AiModel model, String prompt, TextChunkHandler handler) {
        if (model == null) {
            throw new BusinessException(ErrorCode.AI_GENERATE_FAILED, "AI 模型未配置");
        }
        if ("MOCK".equalsIgnoreCase(model.getProvider())) {
            return mockAiProvider.streamChat(model, prompt, handler);
        }
        return deepSeekClient.streamChat(model, prompt, handler);
    }
}
