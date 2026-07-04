package com.yunxi.ai.module.ai;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@Repository
public class AiToolRepository {

    private static final String HOME_CORE_CATEGORY = "HOME_CORE";

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<AiTool> toolRowMapper = (rs, rowNum) -> {
        AiTool tool = new AiTool();
        tool.setId(rs.getLong("id"));
        tool.setCode(rs.getString("code"));
        tool.setName(rs.getString("name"));
        tool.setDescription(rs.getString("description"));
        tool.setIcon(rs.getString("icon"));
        tool.setCategory(rs.getString("category"));
        tool.setModelCode(rs.getString("model_code"));
        tool.setInputSchema(rs.getString("input_schema"));
        tool.setPromptTemplate(rs.getString("prompt_template"));
        tool.setSortOrder(rs.getInt("sort_order"));
        tool.setEnabled(rs.getInt("enabled"));
        return tool;
    };

    private final RowMapper<AiToolCategory> categoryRowMapper = (rs, rowNum) -> {
        AiToolCategory category = new AiToolCategory();
        category.setId(rs.getLong("id"));
        category.setCode(rs.getString("code"));
        category.setName(rs.getString("name"));
        category.setDescription(rs.getString("description"));
        category.setSortOrder(rs.getInt("sort_order"));
        category.setEnabled(rs.getInt("enabled"));
        return category;
    };

    public AiToolRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<AiTool> findHomeTools() {
        return jdbcTemplate.query(
                "SELECT id, code, name, description, icon, category, model_code, input_schema, prompt_template, sort_order, enabled " +
                        "FROM ai_tool WHERE enabled = 1 AND category = ? ORDER BY sort_order ASC, id ASC",
                toolRowMapper,
                HOME_CORE_CATEGORY
        );
    }

    public AiTool findEnabledByCode(String toolCode) {
        List<AiTool> tools = jdbcTemplate.query(
                "SELECT id, code, name, description, icon, category, model_code, input_schema, prompt_template, sort_order, enabled " +
                        "FROM ai_tool WHERE enabled = 1 AND code = ? LIMIT 1",
                toolRowMapper,
                toolCode
        );
        return tools.isEmpty() ? null : tools.get(0);
    }

    public List<AiToolCategory> findTemplateCategories() {
        return jdbcTemplate.query(
                "SELECT id, code, name, description, sort_order, enabled FROM ai_tool_category " +
                        "WHERE enabled = 1 AND code <> ? ORDER BY sort_order ASC, id ASC",
                categoryRowMapper,
                HOME_CORE_CATEGORY
        );
    }

    public List<AiTool> findTemplateTools(String keyword) {
        String baseSql = "SELECT id, code, name, description, icon, category, model_code, input_schema, prompt_template, sort_order, enabled " +
                "FROM ai_tool WHERE enabled = 1 AND category <> ?";
        List<Object> args = new ArrayList<Object>();
        args.add(HOME_CORE_CATEGORY);

        if (StringUtils.hasText(keyword)) {
            baseSql += " AND (name LIKE ? OR description LIKE ? OR code LIKE ?)";
            String likeKeyword = "%" + keyword.trim() + "%";
            args.add(likeKeyword);
            args.add(likeKeyword);
            args.add(likeKeyword);
        }

        baseSql += " ORDER BY sort_order ASC, id ASC";
        return jdbcTemplate.query(baseSql, toolRowMapper, args.toArray());
    }
}
