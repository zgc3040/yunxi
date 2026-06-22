package com.yunxi.one.chat;

import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import com.yunxi.one.common.api.BusinessException;
import com.yunxi.one.model.ActiveModelService;
import com.yunxi.one.model.ModelConfig;
import com.yunxi.one.model.OpenAiCompatibleModelClient;
import com.yunxi.one.model.dto.ChatModelRequest;
import com.yunxi.one.model.dto.ChatModelResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ChatModelRouter {

    private static final Logger log = LoggerFactory.getLogger(ChatModelRouter.class);

    private final OpenAiCompatibleModelClient modelClient;
    private final ActiveModelService activeModelService;
    private final AdminPlatformConfigService platformConfigService;

    public ChatModelRouter(OpenAiCompatibleModelClient modelClient, ActiveModelService activeModelService,
                           AdminPlatformConfigService platformConfigService) {
        this.modelClient = modelClient;
        this.activeModelService = activeModelService;
        this.platformConfigService = platformConfigService;
    }

    public ChatModelResponse call(ChatModelRequest request, String videoDataUrl, Long userId, String messageId) {
        if (videoDataUrl != null && !videoDataUrl.isBlank()) {
            return callVideoModel(request);
        }
        return callWithFallback(request, userId, messageId);
    }

    private ChatModelResponse callVideoModel(ChatModelRequest request) {
        String modelKey = platformConfigService.findConfigValue("chat", "videoModelKey")
                .filter(value -> !value.isBlank()).orElse("mimo-v2.5");
        request.setModel(modelKey);
        ModelConfig config = findConfig(modelKey);
        return config == null
                ? modelClient.chat(request)
                : modelClient.chat(request, config.baseUrl(), config.apiKey());
    }

    private ChatModelResponse callWithFallback(ChatModelRequest request, Long userId, String messageId) {
        List<ModelConfig> pool = activeModelService.pool();
        if (pool.isEmpty()) {
            return modelClient.chat(request);
        }
        int startIndex = preferredIndex(pool, request.getModel());
        Exception lastException = null;
        for (int attempt = 0; attempt < pool.size(); attempt++) {
            ModelConfig config = pool.get((startIndex + attempt) % pool.size());
            request.setModel(config.modelKey());
            try {
                log.info("Trying model {} (attempt {}/{}) userId={}, msgId={}",
                        config.modelKey(), attempt + 1, pool.size(), userId, messageId);
                ChatModelResponse response = modelClient.chat(request, config.baseUrl(), config.apiKey());
                if (attempt > 0) {
                    activeModelService.setActiveModelKey(config.modelKey());
                }
                return response;
            } catch (Exception exception) {
                lastException = exception;
                log.warn("Model {} failed userId={}, msgId={}: {}",
                        config.modelKey(), userId, messageId, exception.getMessage());
            }
        }
        throw new BusinessException(50302, lastException == null
                ? "所有模型调用失败"
                : "所有模型调用失败: " + lastException.getMessage());
    }

    private ModelConfig findConfig(String modelKey) {
        return activeModelService.pool().stream()
                .filter(config -> config.modelKey().equals(modelKey))
                .findFirst().orElse(null);
    }

    private static int preferredIndex(List<ModelConfig> pool, String preferredModel) {
        for (int index = 0; index < pool.size(); index++) {
            if (pool.get(index).modelKey().equals(preferredModel)) {
                return index;
            }
        }
        return 0;
    }
}
