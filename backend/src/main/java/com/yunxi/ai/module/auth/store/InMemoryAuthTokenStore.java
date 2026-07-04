package com.yunxi.ai.module.auth.store;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class InMemoryAuthTokenStore implements AuthTokenStore {

    private final JdbcTemplate jdbcTemplate;

    public InMemoryAuthTokenStore(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void save(String token, Long userId, long ttlMillis) {
        LocalDateTime expiresAt = LocalDateTime.now().plusNanos(ttlMillis * 1000000L);
        jdbcTemplate.update(
                "INSERT INTO auth_token (token, user_id, expires_at) VALUES (?, ?, ?) " +
                        "ON DUPLICATE KEY UPDATE user_id = VALUES(user_id), expires_at = VALUES(expires_at), updated_at = NOW()",
                token,
                userId,
                Timestamp.valueOf(expiresAt)
        );
    }

    @Override
    public Long getUserId(String token) {
        if (token == null) {
            return null;
        }
        List<Long> userIds = jdbcTemplate.query(
                "SELECT user_id FROM auth_token WHERE token = ? AND expires_at > NOW() LIMIT 1",
                (rs, rowNum) -> rs.getLong("user_id"),
                token
        );
        if (userIds.isEmpty()) {
            jdbcTemplate.update("DELETE FROM auth_token WHERE token = ?", token);
            return null;
        }
        return userIds.get(0);
    }

    @Override
    public void remove(String token) {
        if (token != null) {
            jdbcTemplate.update("DELETE FROM auth_token WHERE token = ?", token);
        }
    }
}
