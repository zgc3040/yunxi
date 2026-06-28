package com.yunxi.one.role;

import com.yunxi.one.role.domain.UserRoleConfig;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.Optional;

import static com.yunxi.one.common.util.DateTimeUtils.toOffsetDateTime;

@Component
public class UserRoleConfigRepository {

    private final JdbcTemplate jdbcTemplate;

    public UserRoleConfigRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<UserRoleConfig> findByUserIdAndRoleId(Long userId, Long roleId) {
        return jdbcTemplate.query("""
                SELECT * FROM user_role_config WHERE user_id = ? AND role_id = ? LIMIT 1
                """, (rs, rowNum) -> {
            UserRoleConfig config = new UserRoleConfig();
            config.setId(rs.getLong("id"));
            config.setUserId(rs.getLong("user_id"));
            config.setRoleId(rs.getLong("role_id"));
            config.setCustomSystemPrompt(rs.getString("custom_system_prompt"));
            config.setCustomCharacterConfig(rs.getString("custom_character_config"));
            config.setCreatedAt(toOffsetDateTime(rs.getTimestamp("created_at")));
            config.setUpdatedAt(toOffsetDateTime(rs.getTimestamp("updated_at")));
            return config;
        }, userId, roleId).stream().findFirst();
    }

    public void save(Long userId, Long roleId, String customSystemPrompt, String customCharacterConfig) {
        jdbcTemplate.update("""
                INSERT INTO user_role_config (user_id, role_id, custom_system_prompt, custom_character_config)
                VALUES (?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    custom_system_prompt = VALUES(custom_system_prompt),
                    custom_character_config = VALUES(custom_character_config)
                """, userId, roleId, customSystemPrompt, customCharacterConfig);
    }

    public void deleteByUserIdAndRoleId(Long userId, Long roleId) {
        jdbcTemplate.update("DELETE FROM user_role_config WHERE user_id = ? AND role_id = ?", userId, roleId);
    }
}
