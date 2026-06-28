package com.yunxi.one.admin.model;

import com.yunxi.one.common.api.BusinessException;
import static com.yunxi.one.common.util.StringUtils.cleanOrEmpty;
import com.yunxi.one.common.security.UrlSafetyValidator;
import com.yunxi.one.model.ActiveModelService;
import com.yunxi.one.model.ModelConfig;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;

import static com.yunxi.one.common.util.DateTimeUtils.toOffsetDateTime;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.List;

@Service
public class AdminChatModelService {
    private final JdbcTemplate jdbcTemplate;
    private final ActiveModelService activeModelService;
    private final RowMapper<ChatModelView> rowMapper = (rs, rowNum) -> new ChatModelView(
            rs.getLong("id"), rs.getString("model_key"), rs.getString("display_name"),
            rs.getString("provider"), rs.getString("base_url"), hasText(rs.getString("api_key")), rs.getBoolean("enabled"),
            rs.getBoolean("default_model"), toOffsetDateTime(rs.getTimestamp("updated_at")));
    private final RowMapper<ModelConfig> configRowMapper = (rs, rowNum) -> new ModelConfig(
            rs.getString("model_key"), rs.getString("base_url"), rs.getString("api_key"));

    public AdminChatModelService(JdbcTemplate jdbcTemplate, ActiveModelService activeModelService) {
        this.jdbcTemplate = jdbcTemplate;
        this.activeModelService = activeModelService;
    }

    public List<ChatModelView> listModels(Boolean enabledOnly) {
        String sql = Boolean.TRUE.equals(enabledOnly)
                ? "SELECT * FROM ai_chat_model WHERE enabled = 1 ORDER BY default_model DESC, id DESC"
                : "SELECT * FROM ai_chat_model ORDER BY default_model DESC, id DESC";
        return jdbcTemplate.query(sql, rowMapper);
    }

    public ModelConfig findConfigById(Long id) {
        List<ModelConfig> configs = jdbcTemplate.query("SELECT * FROM ai_chat_model WHERE id = ? LIMIT 1", configRowMapper, id);
        return configs.stream().findFirst().orElseThrow(() -> new BusinessException(40461, "模型未找到"));
    }

    public ChatModelView createModel(SaveChatModelRequest request) {
        UrlSafetyValidator.requireSafePublicUrl(request.getBaseUrl());
        OffsetDateTime now = OffsetDateTime.now();
        if (Boolean.TRUE.equals(request.getDefaultModel())) {
            jdbcTemplate.update("UPDATE ai_chat_model SET default_model = 0");
        }
        KeyHolder keyHolder = new GeneratedKeyHolder();
        try {
            jdbcTemplate.update(connection -> {
                PreparedStatement statement = connection.prepareStatement("""
                        INSERT INTO ai_chat_model(model_key, display_name, provider, base_url, enabled, default_model,
                            api_key, created_at, updated_at)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """, Statement.RETURN_GENERATED_KEYS);
                fillStatement(statement, request, now);
                return statement;
            }, keyHolder);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(40091, "模型标识「" + cleanOrEmpty(request.getModelKey()) + "」已存在，请使用不同的标识");
        }
        activeModelService.refreshModelPool();
        return findById(keyHolder.getKey().longValue());
    }

    public ChatModelView updateModel(Long id, SaveChatModelRequest request) {
        UrlSafetyValidator.requireSafePublicUrl(request.getBaseUrl());
        if (Boolean.TRUE.equals(request.getDefaultModel())) {
            jdbcTemplate.update("UPDATE ai_chat_model SET default_model = 0 WHERE id <> ?", id);
        }
        int updated = jdbcTemplate.update("""
                UPDATE ai_chat_model
                SET model_key = ?, display_name = ?, provider = ?, base_url = ?,
                    api_key = CASE WHEN ? = '' THEN api_key ELSE ? END,
                    enabled = ?, default_model = ?,
                    updated_at = ?
                WHERE id = ?
                """, cleanOrEmpty(request.getModelKey()), cleanOrEmpty(request.getDisplayName()), cleanOrEmpty(request.getProvider()),
                cleanOrEmpty(request.getBaseUrl()), cleanOrEmpty(request.getApiKey()), cleanOrEmpty(request.getApiKey()),
                request.getEnabled() == null || request.getEnabled(),
                Boolean.TRUE.equals(request.getDefaultModel()), Timestamp.from(OffsetDateTime.now().toInstant()), id);
        if (updated == 0) {
            throw new BusinessException(40461, "模型未找到");
        }
        activeModelService.refreshModelPool();
        return findById(id);
    }

    public void deleteModel(Long id) {
        jdbcTemplate.update("DELETE FROM ai_chat_model WHERE id = ?", id);
        activeModelService.refreshModelPool();
    }

    private ChatModelView findById(Long id) {
        List<ChatModelView> models = jdbcTemplate.query("SELECT * FROM ai_chat_model WHERE id = ? LIMIT 1", rowMapper, id);
        return models.stream().findFirst().orElseThrow(() -> new BusinessException(40461, "模型未找到"));
    }

    private void fillStatement(PreparedStatement statement, SaveChatModelRequest request, OffsetDateTime now)
            throws java.sql.SQLException {
        statement.setString(1, cleanOrEmpty(request.getModelKey()));
        statement.setString(2, cleanOrEmpty(request.getDisplayName()));
        statement.setString(3, cleanOrEmpty(request.getProvider()));
        statement.setString(4, cleanOrEmpty(request.getBaseUrl()));
        statement.setBoolean(5, request.getEnabled() == null || request.getEnabled());
        statement.setBoolean(6, Boolean.TRUE.equals(request.getDefaultModel()));
        statement.setString(7, cleanOrEmpty(request.getApiKey()));
        statement.setTimestamp(8, Timestamp.from(now.toInstant()));
        statement.setTimestamp(9, Timestamp.from(now.toInstant()));
    }

    private static boolean hasText(String value) { return value != null && !value.trim().isEmpty(); }
}
