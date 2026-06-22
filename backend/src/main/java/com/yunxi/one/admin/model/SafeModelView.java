package com.yunxi.one.admin.model;

import com.yunxi.one.model.ModelConfig;

/**
 * 不含 apiKey 的模型视图，防止密钥泄露到前端。
 */
public record SafeModelView(String modelKey, String baseUrl) {
    public static SafeModelView from(ModelConfig config) {
        return new SafeModelView(config.modelKey(), config.baseUrl());
    }
}
