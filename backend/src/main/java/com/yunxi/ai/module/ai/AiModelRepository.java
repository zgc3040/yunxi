package com.yunxi.ai.module.ai;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class AiModelRepository {

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<AiModel> rowMapper = (rs, rowNum) -> {
        AiModel model = new AiModel();
        model.setId(rs.getLong("id"));
        model.setCode(rs.getString("code"));
        model.setName(rs.getString("name"));
        model.setProvider(rs.getString("provider"));
        model.setModelName(rs.getString("model_name"));
        model.setBaseUrl(rs.getString("base_url"));
        model.setApiKey(rs.getString("api_key"));
        model.setApiKeyEnv(rs.getString("api_key_env"));
        model.setTemperature(rs.getObject("temperature") == null ? null : rs.getDouble("temperature"));
        model.setMaxTokens(rs.getObject("max_tokens") == null ? null : rs.getInt("max_tokens"));
        model.setSystemPrompt(rs.getString("system_prompt"));
        model.setSortOrder(rs.getInt("sort_order"));
        model.setEnabled(rs.getInt("enabled"));
        return model;
    };

    public AiModelRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public AiModel findEnabledByCode(String code) {
        List<AiModel> models = jdbcTemplate.query(
                "SELECT id, code, name, provider, model_name, base_url, api_key, api_key_env, temperature, max_tokens, system_prompt, sort_order, enabled FROM ai_model " +
                        "WHERE code = ? AND enabled = 1 LIMIT 1",
                rowMapper,
                code
        );
        return models.isEmpty() ? null : models.get(0);
    }

    public AiModel findById(Long id) {
        List<AiModel> models = jdbcTemplate.query(
                "SELECT id, code, name, provider, model_name, base_url, api_key, api_key_env, temperature, max_tokens, system_prompt, sort_order, enabled FROM ai_model " +
                        "WHERE id = ? LIMIT 1",
                rowMapper,
                id
        );
        return models.isEmpty() ? null : models.get(0);
    }

    public AiModel findFirstEnabled() {
        List<AiModel> models = jdbcTemplate.query(
                "SELECT id, code, name, provider, model_name, base_url, api_key, api_key_env, temperature, max_tokens, system_prompt, sort_order, enabled FROM ai_model " +
                        "WHERE enabled = 1 ORDER BY sort_order ASC, id ASC LIMIT 1",
                rowMapper
        );
        return models.isEmpty() ? null : models.get(0);
    }
}
