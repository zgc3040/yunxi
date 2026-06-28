package com.yunxi.one.chat;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunxi.one.chat.dto.MemoryHit;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Comparator;

@Repository
public class MemoryRepository {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public MemoryRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public List<MemoryHit> recall(Long userId, Long roleId, List<Double> embedding, int limit) {
        try {
            int candidateLimit = Math.min(1000, Math.max(200, Math.max(1, limit) * 20));
            List<StoredMemory> candidates = jdbcTemplate.query("""
                            SELECT id, content, embedding_json
                            FROM chat_memory
                            WHERE user_id = ? AND role_id = ?
                            ORDER BY created_at DESC
                            LIMIT ?
                            """,
                    (rs, rowNum) -> new StoredMemory(rs.getLong("id"), rs.getString("content"),
                            parseEmbedding(rs.getString("embedding_json"))), userId, roleId, candidateLimit);
            return candidates.stream()
                    .map(memory -> new MemoryHit(memory.id(), memory.content(),
                            cosineSimilarity(embedding, memory.embedding())))
                    .sorted(Comparator.comparingDouble(MemoryHit::getScore).reversed()
                            .thenComparing(MemoryHit::getId, Comparator.reverseOrder()))
                    .limit(Math.max(1, limit))
                    .toList();
        } catch (Exception exception) {
            return List.of();
        }
    }

    public void deleteMemories(Long userId, Long roleId) {
        try {
            jdbcTemplate.update("DELETE FROM chat_memory WHERE user_id = ? AND role_id = ?", userId, roleId);
        } catch (Exception ignored) {
        }
    }

    public void saveMemory(Long userId, Long roleId, String sourceMessageId, String content, List<Double> embedding) {
        if (content == null || content.isBlank()) {
            return;
        }
        try {
            jdbcTemplate.update("""
                    INSERT INTO chat_memory(user_id, role_id, source_message_id, content, embedding_json, created_at)
                    VALUES (?, ?, ?, ?, ?, ?)
                    ON DUPLICATE KEY UPDATE content = VALUES(content), embedding_json = VALUES(embedding_json)
                    """, userId, roleId, sourceMessageId, content,
                    embedding == null || embedding.isEmpty() ? null : objectMapper.writeValueAsString(embedding),
                    OffsetDateTime.now());
        } catch (Exception ignored) {
            // Memory persistence must not block the user-facing reply.
        }
    }

    private List<Double> parseEmbedding(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ignored) {
            return List.of();
        }
    }

    private double cosineSimilarity(List<Double> left, List<Double> right) {
        if (left == null || right == null || left.isEmpty() || left.size() != right.size()) return 0.0;
        double dot = 0.0;
        double leftNorm = 0.0;
        double rightNorm = 0.0;
        for (int i = 0; i < left.size(); i++) {
            double a = left.get(i);
            double b = right.get(i);
            dot += a * b;
            leftNorm += a * a;
            rightNorm += b * b;
        }
        if (leftNorm == 0.0 || rightNorm == 0.0) return 0.0;
        return dot / (Math.sqrt(leftNorm) * Math.sqrt(rightNorm));
    }

    private record StoredMemory(Long id, String content, List<Double> embedding) {}
}
