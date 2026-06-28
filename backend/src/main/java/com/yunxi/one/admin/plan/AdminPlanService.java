package com.yunxi.one.admin.plan;

import com.yunxi.one.common.api.BusinessException;
import com.yunxi.one.common.model.PageQuery;
import com.yunxi.one.common.model.PageResult;
import static com.yunxi.one.common.util.StringUtils.cleanOrEmpty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;

import static com.yunxi.one.common.util.DateTimeUtils.toOffsetDateTime;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

@Service
public class AdminPlanService {
    private static final Logger log = LoggerFactory.getLogger(AdminPlanService.class);
    private final JdbcTemplate jdbcTemplate;
    private final RowMapper<PlanView> rowMapper = (rs, rowNum) -> new PlanView(
            rs.getLong("id"), rs.getString("plan_type"), rs.getString("plan_name"), rs.getString("description"),
            rs.getBigDecimal("price"), rs.getBigDecimal("original_price"), rs.getInt("validity_days"),
            rs.getLong("quota_tokens"), rs.getString("left_label"), rs.getString("right_label"),
            rs.getInt("sort_order"), rs.getBoolean("enabled"), rs.getString("allowed_features"),
            rs.getObject("context_turns", Integer.class),
            toOffsetDateTime(rs.getTimestamp("update_time")));

    public AdminPlanService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public PageResult<PlanView> listPlans(PageQuery query, String planType, String keyword) {
        QueryParts parts = buildWhere(planType, keyword);
        try {
            Long total = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM membership_plan " + parts.whereSql,
                    Long.class, parts.args.toArray());
            List<Object> listArgs = new ArrayList<>(parts.args);
            listArgs.add(query.getPageSize());
            listArgs.add(query.offset());
            List<PlanView> plans = jdbcTemplate.query("""
                    SELECT * FROM membership_plan
                    """ + parts.whereSql + """
                    ORDER BY sort_order ASC, id DESC
                    LIMIT ? OFFSET ?
                    """, rowMapper, listArgs.toArray());
            return PageResult.of(plans, total == null ? 0 : total, query);
        } catch (DataAccessException exception) {
            log.error("套餐查询失败 whereSql={} args={}", parts.whereSql, parts.args, exception);
            throw new BusinessException(40072, "套餐表查询失败: " + exception.getMostSpecificCause().getMessage());
        }
    }

    public PlanView createPlan(SavePlanRequest request) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO membership_plan(plan_type, plan_name, description, price, original_price, validity_days,
                        quota_tokens, left_label, right_label, sort_order, enabled, allowed_features, context_turns)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS);
            fillStatement(statement, request);
            return statement;
        }, keyHolder);
        return findById(keyHolder.getKey().longValue());
    }

    public PlanView updatePlan(Long id, SavePlanRequest request) {
        int updated = jdbcTemplate.update("""
                UPDATE membership_plan
                SET plan_type = ?, plan_name = ?, description = ?, price = ?, original_price = ?, validity_days = ?,
                    quota_tokens = ?, left_label = ?, right_label = ?, sort_order = ?, enabled = ?, allowed_features = ?,
                    context_turns = ?
                WHERE id = ? AND is_deleted = 0
                """, cleanType(request.getPlanType()), cleanOrEmpty(request.getPlanName()), cleanOrEmpty(request.getDescription()),
                request.getPrice(), request.getOriginalPrice(), intValue(request.getValidityDays(), 30),
                longValue(request.getQuotaTokens()), cleanOrEmpty(request.getLeftLabel()), cleanOrEmpty(request.getRightLabel()),
                intValue(request.getSortOrder(), 0),
                request.getEnabled() == null || request.getEnabled(),
                cleanOrEmpty(request.getAllowedFeatures()), request.getContextTurns(), id);
        if (updated == 0) {
            throw new BusinessException(40471, "套餐未找到");
        }
        return findById(id);
    }

    public void updateEnabled(Long id, Boolean enabled) {
        int updated = jdbcTemplate.update("UPDATE membership_plan SET enabled = ? WHERE id = ? AND is_deleted = 0",
                Boolean.TRUE.equals(enabled), id);
        if (updated == 0) {
            throw new BusinessException(40471, "套餐未找到");
        }
    }

    public void deletePlan(Long id) {
        int updated = jdbcTemplate.update("UPDATE membership_plan SET is_deleted = 1, enabled = 0 WHERE id = ?", id);
        if (updated == 0) {
            throw new BusinessException(40471, "套餐未找到");
        }
    }

    private PlanView findById(Long id) {
        return jdbcTemplate.query("SELECT * FROM membership_plan WHERE id = ? AND is_deleted = 0 LIMIT 1", rowMapper, id)
                .stream()
                .findFirst()
                .orElseThrow(() -> new BusinessException(40471, "套餐未找到"));
    }

    private void fillStatement(PreparedStatement statement, SavePlanRequest request) throws java.sql.SQLException {
        statement.setString(1, cleanType(request.getPlanType()));
        statement.setString(2, cleanOrEmpty(request.getPlanName()));
        statement.setString(3, cleanOrEmpty(request.getDescription()));
        statement.setBigDecimal(4, request.getPrice());
        statement.setBigDecimal(5, request.getOriginalPrice());
        statement.setInt(6, intValue(request.getValidityDays(), 30));
        statement.setLong(7, longValue(request.getQuotaTokens()));
        statement.setString(8, cleanOrEmpty(request.getLeftLabel()));
        statement.setString(9, cleanOrEmpty(request.getRightLabel()));
        statement.setInt(10, intValue(request.getSortOrder(), 0));
        statement.setBoolean(11, request.getEnabled() == null || request.getEnabled());
        statement.setString(12, cleanOrEmpty(request.getAllowedFeatures()));
        if (request.getContextTurns() != null) {
            statement.setInt(13, request.getContextTurns());
        } else {
            statement.setNull(13, java.sql.Types.INTEGER);
        }
    }

    private static QueryParts buildWhere(String planType, String keyword) {
        QueryParts parts = new QueryParts();
        parts.whereSql = "WHERE is_deleted = 0";
        if (planType != null && !planType.isBlank()) {
            parts.whereSql += " AND plan_type = ?";
            parts.args.add(cleanType(planType));
        }
        if (keyword != null && !keyword.isBlank()) {
            parts.whereSql += " AND (plan_name LIKE ? OR description LIKE ?)";
            String like = "%" + keyword.trim() + "%";
            parts.args.add(like);
            parts.args.add(like);
        }
        return parts;
    }

    private static String cleanType(String value) {
        return value == null || value.isBlank() ? "MEMBER" : value.trim().toUpperCase();
    }

    private static int intValue(Integer value, int fallback) {
        return value == null ? fallback : value;
    }

    private static long longValue(Long value) {
        return value == null ? 0L : value;
    }

    private static final class QueryParts {
        private String whereSql;
        private final List<Object> args = new ArrayList<>();
    }
}
