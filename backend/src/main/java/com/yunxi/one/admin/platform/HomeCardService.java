package com.yunxi.one.admin.platform;

import com.yunxi.one.common.api.BusinessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.List;

import static com.yunxi.one.common.util.DateTimeUtils.toOffsetDateTime;

@Service
public class HomeCardService {
    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<HomeCardView> rowMapper = (rs, rowNum) -> new HomeCardView(
            rs.getLong("id"),
            rs.getInt("sort_order"),
            rs.getString("card_type"),
            rs.getString("title"),
            rs.getString("description"),
            rs.getBoolean("enabled"),
            toOffsetDateTime(rs.getTimestamp("created_at")),
            toOffsetDateTime(rs.getTimestamp("updated_at")));

    public HomeCardService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<HomeCardView> listAll() {
        return jdbcTemplate.query("SELECT * FROM home_card ORDER BY sort_order ASC, id ASC", rowMapper);
    }

    public List<HomeCardView> listEnabled() {
        return jdbcTemplate.query("SELECT * FROM home_card WHERE enabled = 1 ORDER BY sort_order ASC, id ASC", rowMapper);
    }

    public HomeCardView create(SaveHomeCardRequest request) {
        OffsetDateTime now = OffsetDateTime.now();
        String cardType = request.getCardType() == null ? "feature" : request.getCardType();
        jdbcTemplate.update("""
                INSERT INTO home_card(sort_order, card_type, title, description, enabled, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, request.getSortOrder(), cardType, request.getTitle(), request.getDescription(),
                request.getEnabled() == null || request.getEnabled(),
                Timestamp.from(now.toInstant()), Timestamp.from(now.toInstant()));
        Long id = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        return findById(id);
    }

    public HomeCardView update(Long id, SaveHomeCardRequest request) {
        OffsetDateTime now = OffsetDateTime.now();
        String cardType = request.getCardType() == null ? "feature" : request.getCardType();
        int updated = jdbcTemplate.update("""
                UPDATE home_card
                SET sort_order = ?, card_type = ?, title = ?, description = ?, enabled = ?, updated_at = ?
                WHERE id = ?
                """, request.getSortOrder(), cardType, request.getTitle(), request.getDescription(),
                request.getEnabled() == null || request.getEnabled(),
                Timestamp.from(now.toInstant()), id);
        if (updated == 0) {
            throw new BusinessException(40401, "卡片不存在");
        }
        return findById(id);
    }

    public void updateEnabled(Long id, boolean enabled) {
        OffsetDateTime now = OffsetDateTime.now();
        int updated = jdbcTemplate.update("""
                UPDATE home_card SET enabled = ?, updated_at = ? WHERE id = ?
                """, enabled, Timestamp.from(now.toInstant()), id);
        if (updated == 0) {
            throw new BusinessException(40401, "卡片不存在");
        }
    }

    public void delete(Long id) {
        int deleted = jdbcTemplate.update("DELETE FROM home_card WHERE id = ?", id);
        if (deleted == 0) {
            throw new BusinessException(40401, "卡片不存在");
        }
    }

    private HomeCardView findById(Long id) {
        List<HomeCardView> result = jdbcTemplate.query("SELECT * FROM home_card WHERE id = ?", rowMapper, id);
        if (result.isEmpty()) {
            throw new BusinessException(40401, "卡片不存在");
        }
        return result.get(0);
    }
}