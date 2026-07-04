package com.yunxi.ai.module.admin;

import com.yunxi.ai.module.admin.dto.AdminDashboardStatsResponse;
import com.yunxi.ai.module.admin.dto.AdminAgentResponse;
import com.yunxi.ai.module.admin.dto.AdminAgentRewardConfigResponse;
import com.yunxi.ai.module.admin.dto.AdminAgentRewardRule;
import com.yunxi.ai.module.admin.dto.AdminGenerationResponse;
import com.yunxi.ai.module.admin.dto.AdminMemberPackageResponse;
import com.yunxi.ai.module.admin.dto.AdminMemberPackageSaveRequest;
import com.yunxi.ai.module.admin.dto.AdminModelResponse;
import com.yunxi.ai.module.admin.dto.AdminModelSaveRequest;
import com.yunxi.ai.module.admin.dto.AdminProviderResponse;
import com.yunxi.ai.module.admin.dto.AdminProviderSaveRequest;
import com.yunxi.ai.module.admin.dto.AdminToolCategoryResponse;
import com.yunxi.ai.module.admin.dto.AdminToolCategorySaveRequest;
import com.yunxi.ai.module.admin.dto.AdminToolSaveRequest;
import com.yunxi.ai.module.admin.dto.AdminToolResponse;
import com.yunxi.ai.module.admin.dto.AdminUserSaveRequest;
import com.yunxi.ai.module.admin.dto.AdminUserResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Repository
public class AdminRepository {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final JdbcTemplate jdbcTemplate;

    public AdminRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public AdminDashboardStatsResponse stats() {
        AdminDashboardStatsResponse response = new AdminDashboardStatsResponse();
        response.setTotalUsers(count("SELECT COUNT(*) FROM sys_user"));
        response.setTodayNewUsers(count("SELECT COUNT(*) FROM sys_user WHERE created_at >= CURDATE() AND created_at < DATE_ADD(CURDATE(), INTERVAL 1 DAY)"));
        response.setTotalMembers(count("SELECT COUNT(*) FROM sys_user WHERE member_level IS NOT NULL AND member_level <> '' AND UPPER(member_level) <> 'FREE' AND (member_expire_time IS NULL OR member_expire_time > NOW())"));
        response.setTotalTools(count("SELECT COUNT(*) FROM ai_tool"));
        response.setTotalGenerations(count("SELECT COUNT(*) FROM ai_generation_record"));
        response.setSuccessGenerations(count("SELECT COUNT(*) FROM ai_generation_record WHERE status = 'SUCCESS'"));
        response.setTotalTokenUsage(count("SELECT COALESCE(SUM(token_usage), 0) FROM ai_generation_record"));
        return response;
    }

    public AdminAccount findAdminByUsername(String username) {
        List<AdminAccount> accounts = jdbcTemplate.query(
                "SELECT id, username, password_hash FROM admin_account WHERE username = ? LIMIT 1",
                (rs, rowNum) -> {
                    AdminAccount account = new AdminAccount();
                    account.setId(rs.getLong("id"));
                    account.setUsername(rs.getString("username"));
                    account.setPasswordHash(rs.getString("password_hash"));
                    return account;
                },
                username
        );
        return accounts.isEmpty() ? null : accounts.get(0);
    }

    public AdminAccount firstAdmin() {
        List<AdminAccount> accounts = jdbcTemplate.query(
                "SELECT id, username, password_hash FROM admin_account ORDER BY id ASC LIMIT 1",
                (rs, rowNum) -> {
                    AdminAccount account = new AdminAccount();
                    account.setId(rs.getLong("id"));
                    account.setUsername(rs.getString("username"));
                    account.setPasswordHash(rs.getString("password_hash"));
                    return account;
                }
        );
        return accounts.isEmpty() ? null : accounts.get(0);
    }

    public void updateAdminAccount(Long id, String username, String passwordHash) {
        if (StringUtils.hasText(passwordHash)) {
            jdbcTemplate.update(
                    "UPDATE admin_account SET username = ?, password_hash = ?, updated_at = NOW() WHERE id = ?",
                    username,
                    passwordHash,
                    id
            );
            return;
        }
        jdbcTemplate.update("UPDATE admin_account SET username = ?, updated_at = NOW() WHERE id = ?", username, id);
    }

    public long countUsers(String keyword, String identityType) {
        QueryParts query = userQuery(keyword, identityType, true);
        return count(query.sql, query.args);
    }

    public List<AdminUserResponse> findUsers(String keyword, String identityType, int offset, int pageSize) {
        QueryParts query = userQuery(keyword, identityType, false);
        query.sql += " ORDER BY u.created_at ASC, u.id ASC LIMIT ? OFFSET ?";
        query.args.add(pageSize);
        query.args.add(offset);
        return jdbcTemplate.query(query.sql, (rs, rowNum) -> {
            AdminUserResponse item = new AdminUserResponse();
            item.setId(rs.getLong("id"));
            item.setUsername(rs.getString("username"));
            item.setNickname(rs.getString("nickname"));
            item.setEmail(rs.getString("email"));
            item.setMobile(rs.getString("mobile"));
            item.setMemberPackageId(rs.getObject("member_package_id") == null ? null : rs.getLong("member_package_id"));
            item.setMemberLevel(StringUtils.hasText(rs.getString("member_package_name")) ? rs.getString("member_package_name") : rs.getString("member_level"));
            Timestamp memberExpireTime = rs.getTimestamp("member_expire_time");
            item.setIsMember(isActiveMember(rs.getString("member_level"), memberExpireTime) ? 1 : 0);
            item.setMemberExpireTime(memberExpireTime == null ? null : memberExpireTime.toLocalDateTime().format(DATE_TIME_FORMATTER));
            item.setAgentPackageId(rs.getObject("agent_package_id") == null ? null : rs.getLong("agent_package_id"));
            item.setAgentLevel(StringUtils.hasText(rs.getString("agent_package_name")) ? rs.getString("agent_package_name") : rs.getString("agent_level"));
            Timestamp agentExpireTime = rs.getTimestamp("agent_expire_time");
            item.setIsAgent(isActiveAgent(rs.getString("agent_level"), agentExpireTime) ? 1 : 0);
            item.setAgentExpireTime(agentExpireTime == null ? null : agentExpireTime.toLocalDateTime().format(DATE_TIME_FORMATTER));
            item.setRemainGenerateCount(rs.getInt("remain_generate_count"));
            item.setTotalGenerateCount(rs.getInt("total_generate_count"));
            item.setStatus(rs.getInt("status"));
            item.setCreatedAt(rs.getTimestamp("created_at"));
            return item;
        }, query.args.toArray());
    }

    public long countAgents(String keyword) {
        QueryParts query = agentQuery(keyword, true);
        return count(query.sql, query.args);
    }

    public List<AdminAgentResponse> findAgents(String keyword, int offset, int pageSize) {
        QueryParts query = agentQuery(keyword, false);
        query.sql += " ORDER BY u.created_at DESC, u.id DESC LIMIT ? OFFSET ?";
        query.args.add(pageSize);
        query.args.add(offset);
        return jdbcTemplate.query(query.sql, (rs, rowNum) -> mapAgent(rs), query.args.toArray());
    }

    public AdminAgentResponse findAgentById(Long id) {
        QueryParts query = agentQuery(null, false);
        query.sql += " AND u.id = ? LIMIT 1";
        query.args.add(id);
        List<AdminAgentResponse> agents = jdbcTemplate.query(query.sql, (rs, rowNum) -> mapAgent(rs), query.args.toArray());
        return agents.isEmpty() ? null : agents.get(0);
    }

    public void createAgentReward(Long agentUserId, String orderNo, BigDecimal amount, String displayName, String remark) {
        jdbcTemplate.update(
                "INSERT INTO agent_commission_record (agent_user_id, buyer_user_id, order_no, package_id, package_name, order_amount, commission_rate, commission_amount, status) " +
                        "VALUES (?, ?, ?, 0, ?, ?, 100, ?, 'SETTLED')",
                agentUserId,
                agentUserId,
                orderNo,
                rewardPackageName("后台奖励", displayName, remark),
                amount,
                amount
        );
    }

    public void saveAgentPlatformRewardTitle(String displayName) {
        if (!StringUtils.hasText(displayName)) {
            return;
        }
        saveConfig("agent_platform_reward_title", displayName.trim());
    }

    public List<Long> findAllActiveAgentIds() {
        return jdbcTemplate.query(
                "SELECT id FROM sys_user WHERE agent_level IS NOT NULL AND agent_level <> '' " +
                        "AND (agent_expire_time IS NULL OR agent_expire_time > NOW()) ORDER BY id ASC",
                (rs, rowNum) -> rs.getLong("id")
        );
    }

    public void clearAgent(Long userId) {
        jdbcTemplate.update(
                "UPDATE sys_user SET agent_level = NULL, agent_expire_time = NULL, updated_at = NOW() WHERE id = ?",
                userId
        );
    }

    public void updateAgentPackage(Long userId, AdminMemberPackageResponse agentPackage) {
        Integer validDays = agentPackage.getValidDays();
        Integer giftMemberDays = agentPackage.getGiftMemberDays();
        if (validDays == null || validDays <= 0) {
            if (giftMemberDays == null || giftMemberDays <= 0) {
                jdbcTemplate.update(
                        "UPDATE sys_user SET agent_level = ?, agent_expire_time = NULL, member_level = ?, member_expire_time = NULL, updated_at = NOW() WHERE id = ?",
                        agentPackage.getName(),
                        "PACKAGE_" + agentPackage.getId(),
                        userId
                );
                return;
            }
            jdbcTemplate.update(
                    "UPDATE sys_user SET agent_level = ?, agent_expire_time = NULL, member_level = ?, member_expire_time = DATE_ADD(NOW(), INTERVAL ? DAY), updated_at = NOW() WHERE id = ?",
                    agentPackage.getName(),
                    "PACKAGE_" + agentPackage.getId(),
                    giftMemberDays,
                    userId
            );
            return;
        }
        if (giftMemberDays == null || giftMemberDays <= 0) {
            jdbcTemplate.update(
                    "UPDATE sys_user SET agent_level = ?, agent_expire_time = DATE_ADD(NOW(), INTERVAL ? DAY), member_level = ?, member_expire_time = NULL, updated_at = NOW() WHERE id = ?",
                    agentPackage.getName(),
                    validDays,
                    "PACKAGE_" + agentPackage.getId(),
                    userId
            );
            return;
        }
        jdbcTemplate.update(
                "UPDATE sys_user SET agent_level = ?, agent_expire_time = DATE_ADD(NOW(), INTERVAL ? DAY), member_level = ?, member_expire_time = DATE_ADD(NOW(), INTERVAL ? DAY), updated_at = NOW() WHERE id = ?",
                agentPackage.getName(),
                validDays,
                "PACKAGE_" + agentPackage.getId(),
                giftMemberDays,
                userId
        );
    }

    public AdminAgentRewardConfigResponse agentRewardConfig() {
        AdminAgentRewardConfigResponse response = new AdminAgentRewardConfigResponse();
        List<AdminAgentRewardRule> rules = parseAgentRewardRules();
        if (rules.isEmpty()) {
            rules.add(defaultAgentRewardRule());
        }
        response.setRules(rules);
        copyFirstRuleToConfig(response, rules.get(0));
        return response;
    }

    public void saveAgentRewardConfig(AdminAgentRewardConfigResponse config) {
        List<AdminAgentRewardRule> rules = config.getRules() == null ? new ArrayList<AdminAgentRewardRule>() : config.getRules();
        if (rules.isEmpty()) {
            rules.add(defaultAgentRewardRule());
        }
        AdminAgentRewardRule first = rules.get(0);
        saveConfig("agent_auto_reward_enabled", first.getEnabled() != null && first.getEnabled() == 1 ? "1" : "0");
        saveConfig("agent_auto_reward_customer_threshold", String.valueOf(Math.max(first.getCustomerThreshold() == null ? 0 : first.getCustomerThreshold(), 0)));
        saveConfig("agent_auto_reward_developer_income_threshold", decimalString(first.getDeveloperIncomeThreshold()));
        saveConfig("agent_auto_reward_amount", decimalString(first.getRewardAmount()));
        saveConfig("agent_platform_reward_title", StringUtils.hasText(first.getDisplayName()) ? first.getDisplayName().trim() : "平台发放奖励");
        saveConfig("agent_auto_reward_remark", StringUtils.hasText(first.getRemark()) ? first.getRemark().trim() : "");
        try {
            saveConfig("agent_auto_reward_rules", OBJECT_MAPPER.writeValueAsString(rules));
        } catch (Exception ex) {
            throw new IllegalStateException("保存自动奖励规则失败", ex);
        }
    }

    public Long createUser(AdminUserSaveRequest request, String passwordHash) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO sys_user (username, nickname, password_hash, member_level, member_expire_time, agent_level, agent_expire_time, remain_generate_count, status) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            statement.setString(1, request.getUsername());
            statement.setString(2, request.getNickname());
            statement.setString(3, passwordHash);
            statement.setString(4, request.getMemberLevel());
            statement.setString(5, request.getMemberExpireTime());
            statement.setString(6, request.getAgentLevel());
            statement.setString(7, request.getAgentExpireTime());
            statement.setInt(8, request.getRemainGenerateCount());
            statement.setInt(9, request.getStatus());
            return statement;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    public void updateUser(Long id, AdminUserSaveRequest request, String passwordHash) {
        if (StringUtils.hasText(passwordHash)) {
            jdbcTemplate.update(
                    "UPDATE sys_user SET username = ?, nickname = ?, password_hash = ?, member_level = ?, " +
                            "member_expire_time = ?, agent_level = ?, agent_expire_time = ?, remain_generate_count = ?, status = ?, updated_at = NOW() WHERE id = ?",
                    request.getUsername(),
                    request.getNickname(),
                    passwordHash,
                    request.getMemberLevel(),
                    request.getMemberExpireTime(),
                    request.getAgentLevel(),
                    request.getAgentExpireTime(),
                    request.getRemainGenerateCount(),
                    request.getStatus(),
                    id
            );
            return;
        }
        jdbcTemplate.update(
                "UPDATE sys_user SET username = ?, nickname = ?, member_level = ?, member_expire_time = ?, agent_level = ?, agent_expire_time = ?, remain_generate_count = ?, " +
                        "status = ?, updated_at = NOW() WHERE id = ?",
                request.getUsername(),
                request.getNickname(),
                request.getMemberLevel(),
                request.getMemberExpireTime(),
                request.getAgentLevel(),
                request.getAgentExpireTime(),
                request.getRemainGenerateCount(),
                request.getStatus(),
                id
        );
    }

    public void updateUserStatus(Long id, int status) {
        jdbcTemplate.update("UPDATE sys_user SET status = ?, updated_at = NOW() WHERE id = ?", status, id);
    }

    public void deleteUser(Long id) {
        // 安全修复：清理所有关联表，避免孤儿数据破坏一致性
        jdbcTemplate.update("DELETE FROM ai_generation_record WHERE user_id = ?", id);
        jdbcTemplate.update("DELETE FROM member_order WHERE user_id = ?", id);
        // 删除前先把该用户作为代理产生的佣金记录、提现订单清掉
        jdbcTemplate.update("DELETE FROM agent_withdrawal_order WHERE user_id = ?", id);
        jdbcTemplate.update("DELETE FROM agent_commission_record WHERE agent_user_id = ?", id);
        jdbcTemplate.update("DELETE FROM agent_commission_record WHERE invited_user_id = ?", id);
        // 解除邀请关系，避免外键悬空
        jdbcTemplate.update("UPDATE sys_user SET inviter_user_id = NULL WHERE inviter_user_id = ?", id);
        // 删除该用户所有未过期 token，立即吊销会话
        jdbcTemplate.update("DELETE FROM auth_token WHERE user_id = ?", id);
        // 用户反馈置 user_id 为 NULL，保留审计记录
        jdbcTemplate.update("UPDATE user_feedback SET user_id = NULL WHERE user_id = ?", id);
        jdbcTemplate.update("DELETE FROM sys_user WHERE id = ?", id);
    }

    public void deleteUsers(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        // ponytail: 批量改 IN 查询，避免循环单条删除的 N 次 RTT
        String placeholders = String.join(",", java.util.Collections.nCopies(ids.size(), "?"));
        jdbcTemplate.update("DELETE FROM ai_generation_record WHERE user_id IN (" + placeholders + ")", ids.toArray());
        jdbcTemplate.update("DELETE FROM member_order WHERE user_id IN (" + placeholders + ")", ids.toArray());
        jdbcTemplate.update("DELETE FROM agent_withdrawal_order WHERE user_id IN (" + placeholders + ")", ids.toArray());
        jdbcTemplate.update("DELETE FROM agent_commission_record WHERE agent_user_id IN (" + placeholders + ")", ids.toArray());
        jdbcTemplate.update("DELETE FROM agent_commission_record WHERE invited_user_id IN (" + placeholders + ")", ids.toArray());
        jdbcTemplate.update("UPDATE sys_user SET inviter_user_id = NULL WHERE inviter_user_id IN (" + placeholders + ")", ids.toArray());
        jdbcTemplate.update("DELETE FROM auth_token WHERE user_id IN (" + placeholders + ")", ids.toArray());
        jdbcTemplate.update("UPDATE user_feedback SET user_id = NULL WHERE user_id IN (" + placeholders + ")", ids.toArray());
        jdbcTemplate.update("DELETE FROM sys_user WHERE id IN (" + placeholders + ")", ids.toArray());
    }

    public long countTools(String keyword, String category) {
        QueryParts query = toolQuery(keyword, category, true);
        return count(query.sql, query.args);
    }

    public List<AdminToolResponse> findTools(String keyword, String category, int offset, int pageSize) {
        QueryParts query = toolQuery(keyword, category, false);
        query.sql += " ORDER BY t.sort_order ASC, t.id ASC LIMIT ? OFFSET ?";
        query.args.add(pageSize);
        query.args.add(offset);
        return jdbcTemplate.query(query.sql, (rs, rowNum) -> {
            AdminToolResponse item = new AdminToolResponse();
            item.setId(rs.getLong("id"));
            item.setCode(rs.getString("code"));
            item.setName(rs.getString("name"));
            item.setDescription(rs.getString("description"));
            item.setIcon(rs.getString("icon"));
            item.setCategory(rs.getString("category"));
            item.setCategoryName(rs.getString("category_name"));
            item.setModelCode(rs.getString("model_code"));
            item.setModelName(rs.getString("model_name"));
            item.setInputSchema(rs.getString("input_schema"));
            item.setPromptTemplate(rs.getString("prompt_template"));
            item.setSortOrder(rs.getInt("sort_order"));
            item.setEnabled(rs.getInt("enabled"));
            return item;
        }, query.args.toArray());
    }

    public Long createTool(AdminToolSaveRequest request) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO ai_tool (code, name, description, icon, category, model_code, input_schema, prompt_template, sort_order, enabled) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            bindTool(statement, request);
            return statement;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    public void updateTool(Long id, AdminToolSaveRequest request) {
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "UPDATE ai_tool SET code = ?, name = ?, description = ?, icon = ?, category = ?, model_code = ?, " +
                            "input_schema = ?, prompt_template = ?, sort_order = ?, enabled = ?, updated_at = NOW() WHERE id = ?"
            );
            bindTool(statement, request);
            statement.setLong(11, id);
            return statement;
        });
    }

    public void updateToolEnabled(Long id, int enabled) {
        jdbcTemplate.update("UPDATE ai_tool SET enabled = ?, updated_at = NOW() WHERE id = ?", enabled, id);
    }

    public void deleteTool(Long id) {
        jdbcTemplate.update("DELETE FROM ai_tool WHERE id = ?", id);
    }

    public void deleteTools(List<Long> ids) {
        jdbcTemplate.update("DELETE FROM ai_tool WHERE id IN (" + placeholders(ids) + ")", ids.toArray());
    }

    public List<AdminToolCategoryResponse> findToolCategories() {
        return jdbcTemplate.query(
                toolCategorySelectSql() + " ORDER BY c.sort_order ASC, c.id ASC",
                (rs, rowNum) -> mapToolCategory(rs)
        );
    }

    public AdminToolCategoryResponse findToolCategoryById(Long id) {
        List<AdminToolCategoryResponse> categories = jdbcTemplate.query(
                toolCategorySelectSql() + " WHERE c.id = ? LIMIT 1",
                (rs, rowNum) -> mapToolCategory(rs),
                id
        );
        return categories.isEmpty() ? null : categories.get(0);
    }

    public AdminToolCategoryResponse findToolCategoryByCode(String code) {
        List<AdminToolCategoryResponse> categories = jdbcTemplate.query(
                toolCategorySelectSql() + " WHERE c.code = ? LIMIT 1",
                (rs, rowNum) -> mapToolCategory(rs),
                code
        );
        return categories.isEmpty() ? null : categories.get(0);
    }

    public Long createToolCategory(AdminToolCategorySaveRequest request) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO ai_tool_category (code, name, description, sort_order, enabled) VALUES (?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            bindToolCategory(statement, request);
            return statement;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    public void updateToolCategory(Long id, AdminToolCategorySaveRequest request) {
        AdminToolCategoryResponse oldCategory = findToolCategoryById(id);
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "UPDATE ai_tool_category SET code = ?, name = ?, description = ?, sort_order = ?, enabled = ?, updated_at = NOW() WHERE id = ?"
            );
            bindToolCategory(statement, request);
            statement.setLong(6, id);
            return statement;
        });
        if (oldCategory != null && !oldCategory.getCode().equals(request.getCode())) {
            jdbcTemplate.update("UPDATE ai_tool SET category = ?, updated_at = NOW() WHERE category = ?", request.getCode(), oldCategory.getCode());
        }
    }

    public void updateToolCategoryEnabled(Long id, int enabled) {
        jdbcTemplate.update("UPDATE ai_tool_category SET enabled = ?, updated_at = NOW() WHERE id = ?", enabled, id);
    }

    public void updateToolsModelByCategory(String categoryCode, String modelCode) {
        jdbcTemplate.update("UPDATE ai_tool_category SET model_code = ?, updated_at = NOW() WHERE code = ?", modelCode, categoryCode);
        jdbcTemplate.update(
                "UPDATE ai_tool SET model_code = ?, updated_at = NOW() WHERE category = ?",
                modelCode,
                categoryCode
        );
    }

    public void deleteToolCategory(Long id) {
        jdbcTemplate.update("DELETE FROM ai_tool_category WHERE id = ?", id);
    }

    public List<AdminModelResponse> findModels() {
        return jdbcTemplate.query(
                "SELECT id, code, name, provider, model_name, base_url, api_key, api_key_env, temperature, max_tokens, system_prompt, sort_order, enabled FROM ai_model ORDER BY sort_order ASC, id ASC",
                (rs, rowNum) -> {
                    AdminModelResponse item = new AdminModelResponse();
                    item.setId(rs.getLong("id"));
                    item.setCode(rs.getString("code"));
                    item.setName(rs.getString("name"));
                    item.setProvider(rs.getString("provider"));
                    item.setModelName(rs.getString("model_name"));
                    item.setBaseUrl(rs.getString("base_url"));
                    item.setApiKeyConfigured(StringUtils.hasText(rs.getString("api_key")));
                    item.setApiKeyEnv(rs.getString("api_key_env"));
                    item.setTemperature(rs.getObject("temperature") == null ? null : rs.getDouble("temperature"));
                    item.setMaxTokens(rs.getObject("max_tokens") == null ? null : rs.getInt("max_tokens"));
                    item.setSystemPrompt(rs.getString("system_prompt"));
                    item.setSortOrder(rs.getInt("sort_order"));
                    item.setEnabled(rs.getInt("enabled"));
                    return item;
                }
        );
    }

    public List<AdminProviderResponse> findProviders() {
        return jdbcTemplate.query(
                "SELECT id, code, name, base_url, api_key_env, sort_order, enabled FROM ai_provider ORDER BY sort_order ASC, id ASC",
                (rs, rowNum) -> mapProvider(rs)
        );
    }

    public AdminProviderResponse findProviderByCode(String code) {
        List<AdminProviderResponse> providers = jdbcTemplate.query(
                "SELECT id, code, name, base_url, api_key_env, sort_order, enabled FROM ai_provider WHERE code = ? LIMIT 1",
                (rs, rowNum) -> mapProvider(rs),
                code
        );
        return providers.isEmpty() ? null : providers.get(0);
    }

    public Long createProvider(AdminProviderSaveRequest request) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO ai_provider (code, name, base_url, api_key_env, sort_order, enabled) VALUES (?, ?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            bindProvider(statement, request);
            return statement;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    public void updateProvider(Long id, AdminProviderSaveRequest request) {
        AdminProviderResponse oldProvider = findProviderById(id);
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "UPDATE ai_provider SET code = ?, name = ?, base_url = ?, api_key_env = ?, sort_order = ?, enabled = ?, updated_at = NOW() WHERE id = ?"
            );
            bindProvider(statement, request);
            statement.setLong(7, id);
            return statement;
        });
        if (oldProvider != null && !oldProvider.getCode().equals(request.getCode())) {
            jdbcTemplate.update("UPDATE ai_model SET provider = ?, updated_at = NOW() WHERE provider = ?", request.getCode(), oldProvider.getCode());
        }
    }

    public void deleteProvider(Long id) {
        jdbcTemplate.update("DELETE FROM ai_provider WHERE id = ?", id);
    }

    private AdminProviderResponse findProviderById(Long id) {
        List<AdminProviderResponse> providers = jdbcTemplate.query(
                "SELECT id, code, name, base_url, api_key_env, sort_order, enabled FROM ai_provider WHERE id = ? LIMIT 1",
                (rs, rowNum) -> mapProvider(rs),
                id
        );
        return providers.isEmpty() ? null : providers.get(0);
    }

    public AdminModelResponse findModelByCode(String code) {
        List<AdminModelResponse> models = jdbcTemplate.query(
                "SELECT id, code, name, provider, model_name, base_url, api_key, api_key_env, temperature, max_tokens, system_prompt, sort_order, enabled FROM ai_model WHERE code = ? LIMIT 1",
                (rs, rowNum) -> {
                    AdminModelResponse item = new AdminModelResponse();
                    item.setId(rs.getLong("id"));
                    item.setCode(rs.getString("code"));
                    item.setName(rs.getString("name"));
                    item.setProvider(rs.getString("provider"));
                    item.setModelName(rs.getString("model_name"));
                    item.setBaseUrl(rs.getString("base_url"));
                    item.setApiKeyConfigured(StringUtils.hasText(rs.getString("api_key")));
                    item.setApiKeyEnv(rs.getString("api_key_env"));
                    item.setTemperature(rs.getObject("temperature") == null ? null : rs.getDouble("temperature"));
                    item.setMaxTokens(rs.getObject("max_tokens") == null ? null : rs.getInt("max_tokens"));
                    item.setSystemPrompt(rs.getString("system_prompt"));
                    item.setSortOrder(rs.getInt("sort_order"));
                    item.setEnabled(rs.getInt("enabled"));
                    return item;
                },
                code
        );
        return models.isEmpty() ? null : models.get(0);
    }

    public Long createModel(AdminModelSaveRequest request) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO ai_model (code, name, provider, model_name, base_url, api_key, api_key_env, temperature, max_tokens, system_prompt, sort_order, enabled) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            bindCreateModel(statement, request);
            return statement;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    public void updateModel(Long id, AdminModelSaveRequest request) {
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "UPDATE ai_model SET code = ?, name = ?, provider = ?, model_name = ?, base_url = ?, api_key_env = ?, " +
                            "temperature = ?, max_tokens = ?, system_prompt = ?, sort_order = ?, enabled = ?, updated_at = NOW() WHERE id = ?"
            );
            bindModel(statement, request);
            statement.setLong(12, id);
            return statement;
        });
        if (StringUtils.hasText(request.getApiKey())) {
            jdbcTemplate.update("UPDATE ai_model SET api_key = ?, updated_at = NOW() WHERE id = ?", request.getApiKey(), id);
        }
    }

    public void updateModelEnabled(Long id, int enabled) {
        jdbcTemplate.update("UPDATE ai_model SET enabled = ?, updated_at = NOW() WHERE id = ?", enabled, id);
    }

    public void deleteModel(Long id) {
        List<String> codes = jdbcTemplate.query(
                "SELECT code FROM ai_model WHERE id = ?",
                (rs, rowNum) -> rs.getString("code"),
                id
        );
        if (!codes.isEmpty()) {
            jdbcTemplate.update("UPDATE ai_tool SET model_code = NULL WHERE model_code = ?", codes.get(0));
        }
        jdbcTemplate.update("DELETE FROM ai_model WHERE id = ?", id);
    }

    public void deleteModels(List<Long> ids) {
        for (Long id : ids) {
            deleteModel(id);
        }
    }

    public long countGenerations(String keyword, String status) {
        QueryParts query = generationQuery(keyword, status, true);
        return count(query.sql, query.args);
    }

    public List<AdminGenerationResponse> findGenerations(String keyword, String status, int offset, int pageSize) {
        QueryParts query = generationQuery(keyword, status, false);
        query.sql += " ORDER BY r.created_at DESC, r.id DESC LIMIT ? OFFSET ?";
        query.args.add(pageSize);
        query.args.add(offset);
        return jdbcTemplate.query(query.sql, (rs, rowNum) -> {
            AdminGenerationResponse item = new AdminGenerationResponse();
            item.setId(rs.getLong("id"));
            item.setUserId(rs.getLong("user_id"));
            item.setUsername(rs.getString("username"));
            item.setToolCode(rs.getString("tool_code"));
            item.setToolName(rs.getString("tool_name"));
            item.setTitle(rs.getString("title"));
            item.setStatus(rs.getString("status"));
            item.setTokenUsage(rs.getInt("token_usage"));
            item.setCreatedAt(rs.getTimestamp("created_at"));
            return item;
        }, query.args.toArray());
    }

    public void deleteGenerations(List<Long> ids) {
        jdbcTemplate.update("DELETE FROM ai_generation_record WHERE id IN (" + placeholders(ids) + ")", ids.toArray());
    }

    public long countMemberPackages(String keyword, String packageType) {
        QueryParts query = memberPackageQuery(keyword, packageType, true);
        return count(query.sql, query.args);
    }

    public List<AdminMemberPackageResponse> findMemberPackages(String keyword, String packageType, int offset, int pageSize) {
        QueryParts query = memberPackageQuery(keyword, packageType, false);
        query.sql += " ORDER BY sort_order ASC, id ASC LIMIT ? OFFSET ?";
        query.args.add(pageSize);
        query.args.add(offset);
        return jdbcTemplate.query(query.sql, (rs, rowNum) -> {
            AdminMemberPackageResponse item = new AdminMemberPackageResponse();
            item.setId(rs.getLong("id"));
            item.setPackageType(rs.getString("package_type"));
            item.setName(rs.getString("name"));
            item.setDescription(rs.getString("description"));
            item.setPrice(rs.getBigDecimal("price"));
            item.setOriginalPrice(rs.getBigDecimal("original_price"));
            item.setGenerateCount(rs.getInt("generate_count"));
            item.setValidDays(rs.getInt("valid_days"));
            item.setGiftMemberDays(rs.getObject("gift_member_days") == null ? null : rs.getInt("gift_member_days"));
            item.setCommissionRate(rs.getBigDecimal("commission_rate"));
            item.setBadgeText(rs.getString("badge_text"));
            item.setRightBadgeText(rs.getString("right_badge_text"));
            item.setSortOrder(rs.getInt("sort_order"));
            item.setEnabled(rs.getInt("enabled"));
            return item;
        }, query.args.toArray());
    }

    public Long createMemberPackage(AdminMemberPackageSaveRequest request) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO member_package (package_type, name, description, price, original_price, generate_count, valid_days, gift_member_days, commission_rate, badge_text, right_badge_text, sort_order, enabled) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            bindMemberPackage(statement, request);
            return statement;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    public void updateMemberPackage(Long id, AdminMemberPackageSaveRequest request) {
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "UPDATE member_package SET package_type = ?, name = ?, description = ?, price = ?, original_price = ?, generate_count = ?, " +
                            "valid_days = ?, gift_member_days = ?, commission_rate = ?, badge_text = ?, right_badge_text = ?, sort_order = ?, enabled = ?, updated_at = NOW() WHERE id = ?"
            );
            bindMemberPackage(statement, request);
            statement.setLong(14, id);
            return statement;
        });
    }

    public void updateMemberPackageEnabled(Long id, int enabled) {
        jdbcTemplate.update("UPDATE member_package SET enabled = ?, updated_at = NOW() WHERE id = ?", enabled, id);
    }

    public AdminMemberPackageResponse findMemberPackageById(Long id) {
        List<AdminMemberPackageResponse> packages = jdbcTemplate.query(
                "SELECT id, package_type, name, description, price, original_price, generate_count, valid_days, gift_member_days, commission_rate, badge_text, right_badge_text, sort_order, enabled FROM member_package WHERE id = ? LIMIT 1",
                (rs, rowNum) -> {
                    AdminMemberPackageResponse item = new AdminMemberPackageResponse();
                    item.setId(rs.getLong("id"));
                    item.setPackageType(rs.getString("package_type"));
                    item.setName(rs.getString("name"));
                    item.setDescription(rs.getString("description"));
                    item.setPrice(rs.getBigDecimal("price"));
                    item.setOriginalPrice(rs.getBigDecimal("original_price"));
                    item.setGenerateCount(rs.getInt("generate_count"));
                    item.setValidDays(rs.getInt("valid_days"));
                    item.setGiftMemberDays(rs.getObject("gift_member_days") == null ? null : rs.getInt("gift_member_days"));
                    item.setCommissionRate(rs.getBigDecimal("commission_rate"));
                    item.setBadgeText(rs.getString("badge_text"));
                    item.setRightBadgeText(rs.getString("right_badge_text"));
                    item.setSortOrder(rs.getInt("sort_order"));
                    item.setEnabled(rs.getInt("enabled"));
                    return item;
                },
                id
        );
        return packages.isEmpty() ? null : packages.get(0);
    }

    public void deleteMemberPackages(List<Long> ids) {
        jdbcTemplate.update("DELETE FROM member_package WHERE id IN (" + placeholders(ids) + ")", ids.toArray());
    }

    public void syncFreeTrialGenerateCount(int count) {
        jdbcTemplate.update(
                "UPDATE sys_user SET remain_generate_count = GREATEST(?, ? - total_generate_count), updated_at = NOW() " +
                        "WHERE member_level IS NULL OR member_level = '' OR member_level = 'FREE'",
                count,
                count
        );
    }

    private QueryParts userQuery(String keyword, String identityType, boolean count) {
        QueryParts query = new QueryParts();
        query.sql = count
                ? "SELECT COUNT(*) FROM sys_user WHERE 1 = 1"
                : "SELECT u.id, u.username, u.nickname, u.email, u.mobile, u.member_level, p.id AS member_package_id, p.name AS member_package_name, u.member_expire_time, " +
                "u.agent_level, ap.id AS agent_package_id, ap.name AS agent_package_name, u.agent_expire_time, u.remain_generate_count, u.total_generate_count, u.status, u.created_at " +
                "FROM sys_user u LEFT JOIN member_package p ON u.member_level = CONCAT('PACKAGE_', p.id) " +
                "LEFT JOIN member_package ap ON u.agent_level = ap.name AND ap.package_type = 'AGENT' WHERE 1 = 1";
        if (StringUtils.hasText(keyword)) {
            query.sql += count ? " AND (username LIKE ? OR nickname LIKE ? OR email LIKE ? OR mobile LIKE ?)" : " AND (u.username LIKE ? OR u.nickname LIKE ? OR u.email LIKE ? OR u.mobile LIKE ?)";
            String like = "%" + keyword.trim() + "%";
            query.args.add(like);
            query.args.add(like);
            query.args.add(like);
            query.args.add(like);
        }
        if ("AGENT".equalsIgnoreCase(identityType)) {
            query.sql += count
                    ? " AND agent_level IS NOT NULL AND agent_level <> '' AND (agent_expire_time IS NULL OR agent_expire_time > NOW())"
                    : " AND u.agent_level IS NOT NULL AND u.agent_level <> '' AND (u.agent_expire_time IS NULL OR u.agent_expire_time > NOW())";
        } else if ("MEMBER".equalsIgnoreCase(identityType)) {
            query.sql += count
                    ? " AND member_level IS NOT NULL AND member_level <> '' AND UPPER(member_level) <> 'FREE' AND (member_expire_time IS NULL OR member_expire_time > NOW()) " +
                    "AND NOT (agent_level IS NOT NULL AND agent_level <> '' AND (agent_expire_time IS NULL OR agent_expire_time > NOW()))"
                    : " AND u.member_level IS NOT NULL AND u.member_level <> '' AND UPPER(u.member_level) <> 'FREE' AND (u.member_expire_time IS NULL OR u.member_expire_time > NOW()) " +
                    "AND NOT (u.agent_level IS NOT NULL AND u.agent_level <> '' AND (u.agent_expire_time IS NULL OR u.agent_expire_time > NOW()))";
        } else if ("NON_MEMBER".equalsIgnoreCase(identityType)) {
            query.sql += count
                    ? " AND NOT (member_level IS NOT NULL AND member_level <> '' AND UPPER(member_level) <> 'FREE' AND (member_expire_time IS NULL OR member_expire_time > NOW())) " +
                    "AND NOT (agent_level IS NOT NULL AND agent_level <> '' AND (agent_expire_time IS NULL OR agent_expire_time > NOW()))"
                    : " AND NOT (u.member_level IS NOT NULL AND u.member_level <> '' AND UPPER(u.member_level) <> 'FREE' AND (u.member_expire_time IS NULL OR u.member_expire_time > NOW())) " +
                    "AND NOT (u.agent_level IS NOT NULL AND u.agent_level <> '' AND (u.agent_expire_time IS NULL OR u.agent_expire_time > NOW()))";
        }
        return query;
    }

    private QueryParts agentQuery(String keyword, boolean count) {
        QueryParts query = new QueryParts();
        query.sql = count
                ? "SELECT COUNT(*) FROM sys_user u WHERE u.agent_level IS NOT NULL AND u.agent_level <> '' AND (u.agent_expire_time IS NULL OR u.agent_expire_time > NOW())"
                : "SELECT u.id, u.username, u.nickname, u.mobile, u.email, u.agent_level, ap.id AS agent_package_id, ap.name AS agent_package_name, u.agent_expire_time, u.created_at, " +
                "(SELECT COUNT(*) FROM sys_user f WHERE f.inviter_user_id = u.id) AS total_customers, " +
                "(SELECT COALESCE(SUM(c.commission_amount), 0) FROM agent_commission_record c WHERE c.agent_user_id = u.id) AS total_income, " +
                "(SELECT COALESCE(SUM(dc.order_amount - dc.commission_amount), 0) FROM agent_commission_record dc WHERE dc.agent_user_id = u.id) AS developer_income, " +
                "(SELECT COALESCE(SUM(sw.actual_amount), 0) FROM agent_withdrawal_order sw WHERE sw.user_id = u.id AND sw.status = 'SUCCESS') AS withdrawn_income " +
                "FROM sys_user u LEFT JOIN member_package ap ON u.agent_level = ap.name AND ap.package_type = 'AGENT' " +
                "WHERE u.agent_level IS NOT NULL AND u.agent_level <> '' AND (u.agent_expire_time IS NULL OR u.agent_expire_time > NOW())";
        if (StringUtils.hasText(keyword)) {
            query.sql += " AND (u.username LIKE ? OR u.nickname LIKE ? OR u.mobile LIKE ? OR u.email LIKE ? OR u.agent_level LIKE ?)";
            String like = "%" + keyword.trim() + "%";
            query.args.add(like);
            query.args.add(like);
            query.args.add(like);
            query.args.add(like);
            query.args.add(like);
        }
        return query;
    }

    private AdminAgentResponse mapAgent(ResultSet rs) throws java.sql.SQLException {
        AdminAgentResponse item = new AdminAgentResponse();
        item.setId(rs.getLong("id"));
        item.setUsername(rs.getString("username"));
        item.setNickname(rs.getString("nickname"));
        item.setMobile(rs.getString("mobile"));
        item.setEmail(rs.getString("email"));
        item.setAgentPackageId(rs.getObject("agent_package_id") == null ? null : rs.getLong("agent_package_id"));
        item.setAgentLevel(StringUtils.hasText(rs.getString("agent_package_name")) ? rs.getString("agent_package_name") : rs.getString("agent_level"));
        Timestamp agentExpireTime = rs.getTimestamp("agent_expire_time");
        item.setAgentExpireTime(agentExpireTime == null ? null : agentExpireTime.toLocalDateTime().format(DATE_TIME_FORMATTER));
        item.setTotalCustomers(rs.getInt("total_customers"));
        item.setTotalIncome(rs.getBigDecimal("total_income"));
        item.setDeveloperIncome(rs.getBigDecimal("developer_income"));
        item.setWithdrawnIncome(rs.getBigDecimal("withdrawn_income"));
        Timestamp createdAt = rs.getTimestamp("created_at");
        item.setCreatedAt(createdAt == null ? null : createdAt.toLocalDateTime().format(DATE_TIME_FORMATTER));
        return item;
    }

    private List<AdminAgentRewardRule> parseAgentRewardRules() {
        String json = config("agent_auto_reward_rules", "");
        if (StringUtils.hasText(json)) {
            try {
                List<AdminAgentRewardRule> rules = OBJECT_MAPPER.readValue(json, new TypeReference<List<AdminAgentRewardRule>>() {});
                if (rules != null && !rules.isEmpty()) {
                    return rules;
                }
            } catch (Exception ignored) {
                // Fall back to the legacy single-rule config when stored JSON is invalid.
            }
        }
        List<AdminAgentRewardRule> rules = new ArrayList<AdminAgentRewardRule>();
        rules.add(defaultAgentRewardRule());
        return rules;
    }

    private AdminAgentRewardRule defaultAgentRewardRule() {
        AdminAgentRewardRule rule = new AdminAgentRewardRule();
        rule.setId("DEFAULT");
        rule.setEnabled(intConfig("agent_auto_reward_enabled", 0));
        rule.setCustomerThreshold(intConfig("agent_auto_reward_customer_threshold", 0));
        rule.setDeveloperIncomeThreshold(decimalConfig("agent_auto_reward_developer_income_threshold", BigDecimal.ZERO));
        rule.setRewardAmount(decimalConfig("agent_auto_reward_amount", BigDecimal.ZERO));
        rule.setDisplayName(config("agent_platform_reward_title", "平台发放奖励"));
        rule.setRemark(config("agent_auto_reward_remark", ""));
        return rule;
    }

    private void copyFirstRuleToConfig(AdminAgentRewardConfigResponse response, AdminAgentRewardRule rule) {
        response.setEnabled(rule.getEnabled());
        response.setCustomerThreshold(rule.getCustomerThreshold());
        response.setDeveloperIncomeThreshold(rule.getDeveloperIncomeThreshold());
        response.setRewardAmount(rule.getRewardAmount());
        response.setDisplayName(rule.getDisplayName());
        response.setRemark(rule.getRemark());
    }

    private String rewardPackageName(String source, String displayName, String remark) {
        return source + "|" + packageText(displayName) + "|" + packageText(remark);
    }

    private String packageText(String value) {
        return StringUtils.hasText(value) ? value.trim().replace("|", "｜") : "";
    }

    private String config(String key, String defaultValue) {
        List<String> values = jdbcTemplate.query(
                "SELECT config_value FROM app_config WHERE config_key = ? LIMIT 1",
                (rs, rowNum) -> rs.getString("config_value"),
                key
        );
        if (values.isEmpty() || !StringUtils.hasText(values.get(0))) {
            return defaultValue;
        }
        return values.get(0);
    }

    private int intConfig(String key, int defaultValue) {
        String value = config(key, String.valueOf(defaultValue));
        try {
            return Integer.parseInt(value.trim());
        } catch (Exception ex) {
            return defaultValue;
        }
    }

    private BigDecimal decimalConfig(String key, BigDecimal defaultValue) {
        String value = config(key, defaultValue.toPlainString());
        try {
            return new BigDecimal(value.trim());
        } catch (Exception ex) {
            return defaultValue;
        }
    }

    private void saveConfig(String key, String value) {
        jdbcTemplate.update(
                "INSERT INTO app_config (config_key, config_value, updated_at) VALUES (?, ?, NOW()) " +
                        "ON DUPLICATE KEY UPDATE config_value = VALUES(config_value), updated_at = NOW()",
                key,
                value == null ? "" : value
        );
    }

    private String decimalString(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(2, BigDecimal.ROUND_HALF_UP).toPlainString();
    }

    private boolean isActiveMember(String memberLevel, Timestamp expireTime) {
        if (!StringUtils.hasText(memberLevel) || "FREE".equalsIgnoreCase(memberLevel)) {
            return false;
        }
        return expireTime == null || expireTime.after(new java.util.Date());
    }

    private boolean isActiveAgent(String agentLevel, Timestamp expireTime) {
        if (!StringUtils.hasText(agentLevel)) {
            return false;
        }
        return expireTime == null || expireTime.after(new java.util.Date());
    }

    private QueryParts toolQuery(String keyword, String category, boolean count) {
        QueryParts query = new QueryParts();
        query.sql = count
                ? "SELECT COUNT(*) FROM ai_tool WHERE 1 = 1"
                : "SELECT t.id, t.code, t.name, t.description, t.icon, t.category, c.name AS category_name, t.model_code, m.name AS model_name, " +
                "t.input_schema, t.prompt_template, t.sort_order, t.enabled FROM ai_tool t LEFT JOIN ai_tool_category c ON t.category = c.code LEFT JOIN ai_model m ON t.model_code = m.code WHERE 1 = 1";
        if (StringUtils.hasText(keyword)) {
            query.sql += count
                    ? " AND (code LIKE ? OR name LIKE ? OR description LIKE ?)"
                    : " AND (t.code LIKE ? OR t.name LIKE ? OR t.description LIKE ?)";
            String like = "%" + keyword.trim() + "%";
            query.args.add(like);
            query.args.add(like);
            query.args.add(like);
        }
        if (StringUtils.hasText(category)) {
            query.sql += count ? " AND category = ?" : " AND t.category = ?";
            query.args.add(category.trim());
        }
        return query;
    }

    private void bindTool(PreparedStatement statement, AdminToolSaveRequest request) throws java.sql.SQLException {
        statement.setString(1, request.getCode());
        statement.setString(2, request.getName());
        statement.setString(3, request.getDescription());
        statement.setString(4, request.getIcon());
        statement.setString(5, request.getCategory());
        statement.setString(6, request.getModelCode());
        statement.setString(7, request.getInputSchema());
        statement.setString(8, request.getPromptTemplate());
        statement.setInt(9, request.getSortOrder() == null ? 0 : request.getSortOrder());
        statement.setInt(10, request.getEnabled() == null ? 1 : request.getEnabled());
    }

    private AdminToolCategoryResponse mapToolCategory(ResultSet rs) throws java.sql.SQLException {
        AdminToolCategoryResponse item = new AdminToolCategoryResponse();
        item.setId(rs.getLong("id"));
        item.setCode(rs.getString("code"));
        item.setName(rs.getString("name"));
        item.setDescription(rs.getString("description"));
        item.setModelCode(rs.getString("model_code"));
        item.setModelName(rs.getString("model_name"));
        item.setSortOrder(rs.getInt("sort_order"));
        item.setEnabled(rs.getInt("enabled"));
        return item;
    }

    private String toolCategorySelectSql() {
        return "SELECT c.id, c.code, c.name, c.description, c.model_code, m.name AS model_name, c.sort_order, c.enabled " +
                "FROM ai_tool_category c LEFT JOIN ai_model m ON c.model_code = m.code";
    }

    private void bindToolCategory(PreparedStatement statement, AdminToolCategorySaveRequest request) throws java.sql.SQLException {
        statement.setString(1, request.getCode());
        statement.setString(2, request.getName());
        statement.setString(3, request.getDescription());
        statement.setInt(4, request.getSortOrder() == null ? 0 : request.getSortOrder());
        statement.setInt(5, request.getEnabled() == null ? 1 : request.getEnabled());
    }

    private AdminProviderResponse mapProvider(ResultSet rs) throws java.sql.SQLException {
        AdminProviderResponse item = new AdminProviderResponse();
        item.setId(rs.getLong("id"));
        item.setCode(rs.getString("code"));
        item.setName(rs.getString("name"));
        item.setBaseUrl(rs.getString("base_url"));
        item.setApiKeyEnv(rs.getString("api_key_env"));
        item.setSortOrder(rs.getInt("sort_order"));
        item.setEnabled(rs.getInt("enabled"));
        return item;
    }

    private void bindProvider(PreparedStatement statement, AdminProviderSaveRequest request) throws java.sql.SQLException {
        statement.setString(1, request.getCode());
        statement.setString(2, request.getName());
        statement.setString(3, request.getBaseUrl());
        statement.setString(4, request.getApiKeyEnv());
        statement.setInt(5, request.getSortOrder() == null ? 0 : request.getSortOrder());
        statement.setInt(6, request.getEnabled() == null ? 1 : request.getEnabled());
    }

    private void bindModel(PreparedStatement statement, AdminModelSaveRequest request) throws java.sql.SQLException {
        statement.setString(1, request.getCode());
        statement.setString(2, request.getName());
        statement.setString(3, request.getProvider());
        statement.setString(4, request.getModelName());
        statement.setString(5, request.getBaseUrl());
        statement.setString(6, request.getApiKeyEnv());
        if (request.getTemperature() == null) {
            statement.setNull(7, java.sql.Types.DECIMAL);
        } else {
            statement.setDouble(7, request.getTemperature());
        }
        if (request.getMaxTokens() == null) {
            statement.setNull(8, java.sql.Types.INTEGER);
        } else {
            statement.setInt(8, request.getMaxTokens());
        }
        statement.setString(9, request.getSystemPrompt());
        statement.setInt(10, request.getSortOrder() == null ? 0 : request.getSortOrder());
        statement.setInt(11, request.getEnabled() == null ? 1 : request.getEnabled());
    }

    private void bindCreateModel(PreparedStatement statement, AdminModelSaveRequest request) throws java.sql.SQLException {
        statement.setString(1, request.getCode());
        statement.setString(2, request.getName());
        statement.setString(3, request.getProvider());
        statement.setString(4, request.getModelName());
        statement.setString(5, request.getBaseUrl());
        statement.setString(6, request.getApiKey());
        statement.setString(7, request.getApiKeyEnv());
        if (request.getTemperature() == null) {
            statement.setNull(8, java.sql.Types.DECIMAL);
        } else {
            statement.setDouble(8, request.getTemperature());
        }
        if (request.getMaxTokens() == null) {
            statement.setNull(9, java.sql.Types.INTEGER);
        } else {
            statement.setInt(9, request.getMaxTokens());
        }
        statement.setString(10, request.getSystemPrompt());
        statement.setInt(11, request.getSortOrder() == null ? 0 : request.getSortOrder());
        statement.setInt(12, request.getEnabled() == null ? 1 : request.getEnabled());
    }

    private QueryParts generationQuery(String keyword, String status, boolean count) {
        QueryParts query = new QueryParts();
        query.sql = count
                ? "SELECT COUNT(*) FROM ai_generation_record r LEFT JOIN sys_user u ON r.user_id = u.id LEFT JOIN ai_tool t ON r.tool_code = t.code WHERE 1 = 1"
                : "SELECT r.id, r.user_id, u.username, r.tool_code, t.name AS tool_name, r.title, r.status, r.token_usage, r.created_at " +
                "FROM ai_generation_record r LEFT JOIN sys_user u ON r.user_id = u.id LEFT JOIN ai_tool t ON r.tool_code = t.code WHERE 1 = 1";
        if (StringUtils.hasText(keyword)) {
            query.sql += " AND (r.tool_code LIKE ? OR t.name LIKE ? OR r.title LIKE ? OR u.username LIKE ?)";
            String like = "%" + keyword.trim() + "%";
            query.args.add(like);
            query.args.add(like);
            query.args.add(like);
            query.args.add(like);
        }
        if (StringUtils.hasText(status)) {
            query.sql += " AND r.status = ?";
            query.args.add(status.trim());
        }
        return query;
    }

    private QueryParts memberPackageQuery(String keyword, String packageType, boolean count) {
        QueryParts query = new QueryParts();
        query.sql = count
                ? "SELECT COUNT(*) FROM member_package WHERE package_type = ?"
                : "SELECT id, package_type, name, description, price, original_price, generate_count, valid_days, gift_member_days, commission_rate, badge_text, right_badge_text, sort_order, enabled FROM member_package WHERE package_type = ?";
        query.args.add(packageType);
        if (StringUtils.hasText(keyword)) {
            query.sql += " AND (name LIKE ? OR description LIKE ?)";
            String like = "%" + keyword.trim() + "%";
            query.args.add(like);
            query.args.add(like);
        }
        return query;
    }

    private long count(String sql) {
        return count(sql, new ArrayList<Object>());
    }

    private long count(String sql, List<Object> args) {
        Long count = jdbcTemplate.queryForObject(sql, args.toArray(), Long.class);
        return count == null ? 0 : count;
    }

    private void bindMemberPackage(PreparedStatement statement, AdminMemberPackageSaveRequest request) throws java.sql.SQLException {
        statement.setString(1, request.getPackageType());
        statement.setString(2, request.getName());
        statement.setString(3, request.getDescription());
        statement.setBigDecimal(4, request.getPrice());
        statement.setBigDecimal(5, request.getOriginalPrice());
        statement.setInt(6, request.getGenerateCount() == null ? 0 : request.getGenerateCount());
        statement.setInt(7, request.getValidDays() == null ? 30 : request.getValidDays());
        if (request.getGiftMemberDays() == null) {
            statement.setNull(8, java.sql.Types.INTEGER);
        } else {
            statement.setInt(8, request.getGiftMemberDays());
        }
        if (request.getCommissionRate() == null) {
            statement.setNull(9, java.sql.Types.DECIMAL);
        } else {
            statement.setBigDecimal(9, request.getCommissionRate());
        }
        statement.setString(10, request.getBadgeText());
        statement.setString(11, request.getRightBadgeText());
        statement.setInt(12, request.getSortOrder() == null ? 0 : request.getSortOrder());
        statement.setInt(13, request.getEnabled() == null ? 1 : request.getEnabled());
    }

    private String placeholders(List<Long> ids) {
        return String.join(",", Collections.nCopies(ids.size(), "?"));
    }

    private static class QueryParts {
        private String sql;
        private final List<Object> args = new ArrayList<Object>();
    }
}
