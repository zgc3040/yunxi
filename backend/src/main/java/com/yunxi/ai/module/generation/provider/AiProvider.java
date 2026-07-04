package com.yunxi.ai.module.generation.provider;

import com.yunxi.ai.module.ai.AiModel;

public interface AiProvider {

    AiCompletion chat(AiModel model, String prompt);
}
