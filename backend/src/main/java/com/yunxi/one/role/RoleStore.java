package com.yunxi.one.role;

import com.yunxi.one.role.domain.AiRole;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import static com.yunxi.one.common.util.DateTimeUtils.toOffsetDateTime;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
public class RoleStore {

    private final JdbcTemplate jdbcTemplate;
    private final RowMapper<AiRole> roleRowMapper = (rs, rowNum) -> {
        AiRole role = new AiRole(rs.getLong("id"), rs.getString("name"),
                toOffsetDateTime(rs.getTimestamp("created_at")));
        role.setPublicId(rs.getString("public_id"));
        role.setAvatarUrl(rs.getString("avatar_url"));
        role.setDescription(rs.getString("description"));
        role.setTags(rs.getString("tags"));
        role.setCreatorUserId(rs.getObject("creator_user_id", Long.class));
        role.setRoleSource(com.yunxi.one.role.domain.RoleSource.valueOf(rs.getString("role_source")));
        role.setVisibility(com.yunxi.one.role.domain.RoleVisibility.valueOf(rs.getString("visibility")));
        role.setReviewStatus(com.yunxi.one.role.domain.RoleReviewStatus.valueOf(rs.getString("review_status")));
        role.setSystemPrompt(rs.getString("system_prompt"));
        role.setCharacterConfig(rs.getString("character_config"));
        role.setModelName(rs.getString("model_name"));
        role.setTemperature(rs.getBigDecimal("temperature"));
        role.setTopP(rs.getBigDecimal("top_p"));
        role.setMaxTokens(rs.getObject("max_tokens", Integer.class));
        int promptVersion = rs.getInt("prompt_version");
        while (role.getPromptVersion() < promptVersion) {
            role.increasePromptVersion();
        }
        role.setEnabled(rs.getInt("status") == 1);
        role.setSortOrder(rs.getInt("sort_order"));
        role.touch(toOffsetDateTime(rs.getTimestamp("updated_at")));
        return role;
    };

    public RoleStore(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<AiRole> listUserVisibleRoles() {
        return jdbcTemplate.query("""
                SELECT * FROM ai_role
                WHERE status = 1 AND visibility = 'PUBLIC' AND role_source = 'PLATFORM'
                ORDER BY sort_order ASC, id ASC
                """, roleRowMapper);
    }

    public List<AiRole> listUserVisibleRoles(Long userId) {
        if (userId == null) {
            return listUserVisibleRoles();
        }
        return jdbcTemplate.query("""
                SELECT * FROM ai_role
                WHERE status = 1 AND ((role_source = 'PLATFORM' AND visibility = 'PUBLIC') OR creator_user_id = ?)
                ORDER BY sort_order ASC, id ASC
                """, roleRowMapper, userId);
    }

    public List<AiRole> listUserOwnedRoles(Long userId) {
        return jdbcTemplate.query("""
                SELECT * FROM ai_role
                WHERE creator_user_id = ?
                ORDER BY sort_order ASC, id ASC
                """, roleRowMapper, userId);
    }

    public List<AiRole> listAdminRoles() {
        return jdbcTemplate.query("""
                SELECT * FROM ai_role
                WHERE role_source = 'PLATFORM'
                ORDER BY sort_order ASC, id ASC
                """, roleRowMapper);
    }

    public List<AiRole> listPendingReviewRoles() {
        return listPendingReviewRoles(null);
    }

    public List<AiRole> listPendingReviewRoles(String keyword) {
        String sql = """
                SELECT r.* FROM ai_role r
                LEFT JOIN sys_user u ON r.creator_user_id = u.id
                WHERE r.role_source = 'USER_CUSTOM'
                """;
        List<Object> args = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql += " AND (r.name LIKE ? OR r.description LIKE ? OR u.phone LIKE ?)";
            String like = "%" + keyword.trim() + "%";
            args.add(like);
            args.add(like);
            args.add(like);
        }
        sql += " ORDER BY r.created_at DESC";
        return jdbcTemplate.query(sql, roleRowMapper, args.toArray());
    }

    public String findUserPhone(Long userId) {
        if (userId == null) return null;
        List<String> phones = jdbcTemplate.queryForList(
                "SELECT phone FROM sys_user WHERE id = ?", String.class, userId);
        return phones.isEmpty() ? null : phones.get(0);
    }

    public Optional<AiRole> findById(Long id) {
        List<AiRole> roles = jdbcTemplate.query("SELECT * FROM ai_role WHERE id = ? LIMIT 1", roleRowMapper, id);
        return roles.stream().findFirst();
    }

    public Optional<AiRole> findByPublicId(String publicId) {
        List<AiRole> roles = jdbcTemplate.query(
                "SELECT * FROM ai_role WHERE public_id = ? LIMIT 1", roleRowMapper, publicId);
        return roles.stream().findFirst();
    }

    public void deleteById(Long id) {
        jdbcTemplate.update("DELETE FROM ai_role_version WHERE role_id = ?", id);
        jdbcTemplate.update("DELETE FROM ai_role WHERE id = ?", id);
    }

    public AiRole create(AiRole role, Long operatorId, String changeReason) {
        insertRole(role);
        saveVersion(role, operatorId, changeReason, role.getCreatedAt());
        return findById(role.getId()).orElse(role);
    }

    public AiRole update(AiRole role) {
        jdbcTemplate.update("""
                UPDATE ai_role
                SET name = ?, avatar_url = ?, description = ?, tags = ?, creator_user_id = ?,
                    role_source = ?, visibility = ?, review_status = ?, system_prompt = ?,
                    character_config = ?, model_name = ?, temperature = ?, top_p = ?, max_tokens = ?,
                    prompt_version = ?, status = ?, sort_order = ?, updated_at = ?
                WHERE id = ?
                """, role.getName(), role.getAvatarUrl(), role.getDescription(), role.getTags(),
                role.getCreatorUserId(), role.getRoleSource().name(), role.getVisibility().name(),
                role.getReviewStatus().name(), role.getSystemPrompt(), role.getCharacterConfig(),
                role.getModelName(), role.getTemperature(), role.getTopP(), role.getMaxTokens(),
                role.getPromptVersion(), role.isEnabled() ? 1 : 0, role.getSortOrder(),
                toTimestamp(role.getUpdatedAt()), role.getId());
        return role;
    }

    public Long nextRoleId() {
        Long maxId = jdbcTemplate.queryForObject("SELECT COALESCE(MAX(id), 0) FROM ai_role", Long.class);
        return (maxId == null ? 0L : maxId) + 1;
    }

    public void saveVersion(AiRole role, Long operatorId, String changeReason, OffsetDateTime now) {
        jdbcTemplate.update("""
                INSERT INTO ai_role_version(role_id, version, system_prompt, character_config,
                    change_reason, created_by, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, role.getId(), role.getPromptVersion(), role.getSystemPrompt(), role.getCharacterConfig(),
                changeReason, operatorId, toTimestamp(now));
    }

    private void insertRole(AiRole role) {
        jdbcTemplate.update("""
                INSERT INTO ai_role(id, public_id, name, avatar_url, description, tags, creator_user_id, role_source,
                    visibility, review_status, system_prompt, character_config, model_name, temperature,
                    top_p, max_tokens, prompt_version, status, sort_order, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, role.getId(), role.getPublicId(), role.getName(), role.getAvatarUrl(), role.getDescription(), role.getTags(),
                role.getCreatorUserId(), role.getRoleSource().name(), role.getVisibility().name(),
                role.getReviewStatus().name(), role.getSystemPrompt(), role.getCharacterConfig(),
                role.getModelName(), role.getTemperature(), role.getTopP(), role.getMaxTokens(),
                role.getPromptVersion(), role.isEnabled() ? 1 : 0, role.getSortOrder(),
                toTimestamp(role.getCreatedAt()), toTimestamp(role.getUpdatedAt()));
    }

    private static Timestamp toTimestamp(OffsetDateTime dateTime) {
        return dateTime == null ? null : Timestamp.from(dateTime.toInstant());
    }

}
