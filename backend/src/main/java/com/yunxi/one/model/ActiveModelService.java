package com.yunxi.one.model;

import com.yunxi.one.auth.AuthProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class ActiveModelService {

    private static final Logger log = LoggerFactory.getLogger(ActiveModelService.class);
    private final JdbcTemplate jdbcTemplate;
    private final OpenAiCompatibleModelClient modelClient;
    private final List<ModelConfig> modelPool = new CopyOnWriteArrayList<>();
    private volatile int currentIndex = 0;
    private volatile String activeModelKey;

    public ActiveModelService(JdbcTemplate jdbcTemplate, AuthProperties authProperties,
                              OpenAiCompatibleModelClient modelClient) {
        this.jdbcTemplate = jdbcTemplate;
        this.modelClient = modelClient;
        refreshModelPool();
    }

    public void refreshModelPool() {
        List<ModelConfig> models = jdbcTemplate.query(
                "SELECT model_key, base_url, api_key FROM ai_chat_model WHERE enabled = 1 ORDER BY default_model DESC, id ASC",
                (rs, rowNum) -> {
                    String dbKey = rs.getString("api_key");
                    String apiKey = (dbKey != null && !dbKey.isBlank()) ? dbKey : modelClient.nextKey();
                    return new ModelConfig(
                            rs.getString("model_key"),
                            rs.getString("base_url"),
                            apiKey
                    );
                });
        modelPool.clear();
        modelPool.addAll(models);
        currentIndex = 0;
        if (!modelPool.isEmpty()) {
            activeModelKey = modelPool.get(0).modelKey();
        }
        log.info("Model pool refreshed count={}, active={}", modelPool.size(), activeModelKey);
    }

    public ModelConfig currentModel() {
        if (modelPool.isEmpty()) {
            return null;
        }
        return modelPool.get(currentIndex % modelPool.size());
    }

    public String getActiveModelKey() {
        return activeModelKey;
    }

    public void setActiveModelKey(String modelKey) {
        for (int i = 0; i < modelPool.size(); i++) {
            if (modelPool.get(i).modelKey().equals(modelKey)) {
                currentIndex = i;
                activeModelKey = modelKey;
                log.info("Active model switched to {} index={}", modelKey, i);
                return;
            }
        }
        log.warn("Model key {} not found in pool", modelKey);
    }

    public ModelConfig switchToNextModel() {
        if (modelPool.isEmpty()) {
            return null;
        }
        if (modelPool.size() == 1) {
            log.warn("Only one model in pool, cannot switch");
            return null;
        }
        currentIndex = (currentIndex + 1) % modelPool.size();
        ModelConfig next = modelPool.get(currentIndex);
        activeModelKey = next.modelKey();
        log.info("Auto-switched to model {} index={}", activeModelKey, currentIndex);
        return next;
    }

    public List<ModelConfig> pool() {
        return List.copyOf(modelPool);
    }
}