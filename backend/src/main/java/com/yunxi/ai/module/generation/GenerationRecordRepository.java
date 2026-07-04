package com.yunxi.ai.module.generation;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;

@Repository
public class GenerationRecordRepository {
    private static final String CHAT_TOOL_MATCH =
            "(r.tool_code IN ('AI_GIRLFRIEND', 'AI_BOYFRIEND') OR r.tool_code IN (" +
                    "SELECT code FROM ai_tool WHERE name IN ('AI女友', 'AI男友')" +
                    "))";
    private static final String CHAT_HISTORY_FILTER =
            "(NOT " + CHAT_TOOL_MATCH + " OR r.id = (" +
                    "SELECT r2.id FROM ai_generation_record r2 " +
                    "WHERE r2.user_id = r.user_id AND r2.tool_code = r.tool_code " +
                    "ORDER BY COALESCE(r2.updated_at, r2.created_at) DESC, r2.id DESC LIMIT 1" +
                    "))";

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<GenerationRecord> rowMapper = (rs, rowNum) -> {
        GenerationRecord record = new GenerationRecord();
        record.setId(rs.getLong("id"));
        record.setUserId(rs.getLong("user_id"));
        record.setToolCode(rs.getString("tool_code"));
        record.setToolIcon(rs.getString("tool_icon"));
        record.setTitle(rs.getString("title"));
        record.setInputContent(rs.getString("input_content"));
        record.setPromptContent(rs.getString("prompt_content"));
        record.setOutputContent(rs.getString("output_content"));
        record.setModelName(rs.getString("model_name"));
        record.setTokenUsage(rs.getInt("token_usage"));
        record.setStatus(rs.getString("status"));
        record.setErrorMessage(rs.getString("error_message"));
        record.setCreatedAt(rs.getTimestamp("created_at"));
        record.setUpdatedAt(rs.getTimestamp("updated_at"));
        return record;
    };

    public GenerationRecordRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Long createPending(Long userId, String toolCode, String title, String inputContent, String promptContent, String modelName) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO ai_generation_record " +
                            "(user_id, tool_code, title, input_content, prompt_content, model_name, token_usage, status) " +
                            "VALUES (?, ?, ?, ?, ?, ?, 0, 'PENDING')",
                    Statement.RETURN_GENERATED_KEYS
            );
            statement.setLong(1, userId);
            statement.setString(2, toolCode);
            statement.setString(3, title);
            statement.setString(4, inputContent);
            statement.setString(5, promptContent);
            statement.setString(6, modelName);
            return statement;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("Failed to create generation record");
        }
        return key.longValue();
    }

    public Long createOrReplacePending(Long userId, String toolCode, String title, String inputContent, String promptContent, String modelName) {
        List<Long> recordIds = jdbcTemplate.query(
                "SELECT id FROM ai_generation_record WHERE user_id = ? AND tool_code = ? " +
                        "ORDER BY COALESCE(updated_at, created_at) DESC, id DESC LIMIT 1",
                (rs, rowNum) -> rs.getLong("id"),
                userId,
                toolCode
        );
        if (recordIds.isEmpty()) {
            return createPending(userId, toolCode, title, inputContent, promptContent, modelName);
        }

        Long recordId = recordIds.get(0);
        jdbcTemplate.update(
                "UPDATE ai_generation_record SET title = ?, input_content = ?, prompt_content = ?, output_content = NULL, " +
                        "model_name = ?, token_usage = 0, status = 'PENDING', error_message = NULL, created_at = NOW(), updated_at = NOW() " +
                        "WHERE id = ? AND user_id = ?",
                title,
                inputContent,
                promptContent,
                modelName,
                recordId,
                userId
        );
        jdbcTemplate.update(
                "DELETE FROM ai_generation_record WHERE user_id = ? AND tool_code = ? AND id <> ?",
                userId,
                toolCode,
                recordId
        );
        return recordId;
    }

    public void markSuccess(Long recordId, String outputContent, int tokenUsage) {
        jdbcTemplate.update(
                "UPDATE ai_generation_record SET output_content = ?, token_usage = ?, status = 'SUCCESS', updated_at = NOW() WHERE id = ?",
                outputContent,
                tokenUsage,
                recordId
        );
    }

    public void markSuccess(Long recordId, String outputContent, int tokenUsage, String modelName) {
        jdbcTemplate.update(
                "UPDATE ai_generation_record SET output_content = ?, token_usage = ?, model_name = ?, status = 'SUCCESS', updated_at = NOW() WHERE id = ?",
                outputContent,
                tokenUsage,
                modelName,
                recordId
        );
    }

    public void markFailed(Long recordId, String errorMessage) {
        jdbcTemplate.update(
                "UPDATE ai_generation_record SET status = 'FAILED', error_message = ?, updated_at = NOW() WHERE id = ?",
                errorMessage,
                recordId
        );
    }

    public long countByUserId(Long userId) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM ai_generation_record r WHERE r.user_id = ? AND " + CHAT_HISTORY_FILTER,
                Long.class,
                userId
        );
        return count == null ? 0 : count;
    }

    public List<GenerationRecord> findPageByUserId(Long userId, int offset, int pageSize) {
        return jdbcTemplate.query(
                "SELECT r.id, r.user_id, r.tool_code, t.icon AS tool_icon, r.title, r.input_content, r.prompt_content, r.output_content, r.model_name, r.token_usage, r.status, r.error_message, r.created_at, r.updated_at " +
                        "FROM ai_generation_record r LEFT JOIN ai_tool t ON r.tool_code = t.code WHERE r.user_id = ? AND " +
                        CHAT_HISTORY_FILTER +
                        " ORDER BY COALESCE(r.updated_at, r.created_at) DESC, r.id DESC LIMIT ? OFFSET ?",
                rowMapper,
                userId,
                pageSize,
                offset
        );
    }

    public GenerationRecord findByIdAndUserId(Long id, Long userId) {
        List<GenerationRecord> records = jdbcTemplate.query(
                "SELECT r.id, r.user_id, r.tool_code, t.icon AS tool_icon, r.title, r.input_content, r.prompt_content, r.output_content, r.model_name, r.token_usage, r.status, r.error_message, r.created_at, r.updated_at " +
                        "FROM ai_generation_record r LEFT JOIN ai_tool t ON r.tool_code = t.code WHERE r.id = ? AND r.user_id = ? LIMIT 1",
                rowMapper,
                id,
                userId
        );
        return records.isEmpty() ? null : records.get(0);
    }

    public boolean deleteByIdAndUserId(Long id, Long userId) {
        int updated = jdbcTemplate.update(
                "DELETE FROM ai_generation_record WHERE id = ? AND user_id = ?",
                id,
                userId
        );
        return updated > 0;
    }
}
