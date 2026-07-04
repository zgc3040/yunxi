package com.yunxi.ai.module.admin;

import com.yunxi.ai.common.api.ErrorCode;
import com.yunxi.ai.common.exception.BusinessException;
import com.yunxi.ai.module.admin.dto.AdminDashboardStatsResponse;
import com.yunxi.ai.module.admin.dto.AdminAgentResponse;
import com.yunxi.ai.module.admin.dto.AdminAgentRewardConfigRequest;
import com.yunxi.ai.module.admin.dto.AdminAgentRewardConfigResponse;
import com.yunxi.ai.module.admin.dto.AdminAgentRewardRequest;
import com.yunxi.ai.module.admin.dto.AdminAgentRewardRule;
import com.yunxi.ai.module.admin.dto.AdminAgentUpdateRequest;
import com.yunxi.ai.module.admin.dto.AdminGenerationResponse;
import com.yunxi.ai.module.admin.dto.AdminLoginRequest;
import com.yunxi.ai.module.admin.dto.AdminLoginResponse;
import com.yunxi.ai.module.admin.dto.AdminMemberPackageResponse;
import com.yunxi.ai.module.admin.dto.AdminMemberPackageSaveRequest;
import com.yunxi.ai.module.admin.dto.AdminModelResponse;
import com.yunxi.ai.module.admin.dto.AdminModelSaveRequest;
import com.yunxi.ai.module.admin.dto.AdminModelTestResponse;
import com.yunxi.ai.module.admin.dto.AdminProfileResponse;
import com.yunxi.ai.module.admin.dto.AdminProfileUpdateRequest;
import com.yunxi.ai.module.admin.dto.AdminProviderResponse;
import com.yunxi.ai.module.admin.dto.AdminProviderSaveRequest;
import com.yunxi.ai.module.admin.dto.AdminToolCategoryResponse;
import com.yunxi.ai.module.admin.dto.AdminToolCategorySaveRequest;
import com.yunxi.ai.module.admin.dto.AdminToolSaveRequest;
import com.yunxi.ai.module.admin.dto.AdminToolResponse;
import com.yunxi.ai.module.admin.dto.AdminUserSaveRequest;
import com.yunxi.ai.module.admin.dto.AdminUserResponse;
import com.yunxi.ai.module.ai.AiModel;
import com.yunxi.ai.module.ai.AiModelRepository;
import com.yunxi.ai.module.generation.provider.AiCompletion;
import com.yunxi.ai.module.generation.provider.RoutingAiProvider;
import com.yunxi.ai.module.generation.dto.PageResponse;
import com.yunxi.ai.module.system.SystemConfigRepository;
import com.yunxi.ai.module.user.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class AdminService {

    private static final long TOKEN_TTL_MILLIS = 12L * 60 * 60 * 1000;
    private static final String HOME_CORE_CATEGORY = "HOME_CORE";
    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Z0-9_]{2,50}$");
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9_]{4,20}$");
    private static final Pattern MEMBER_LEVEL_PATTERN = Pattern.compile("^[A-Z0-9_]{2,30}$");
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final AdminProperties adminProperties;
    private final AdminTokenStore adminTokenStore;
    private final AdminRepository adminRepository;
    private final UserRepository userRepository;
    private final SystemConfigRepository systemConfigRepository;
    private final AiModelRepository aiModelRepository;
    private final RoutingAiProvider routingAiProvider;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;

    public AdminService(AdminProperties adminProperties,
                        AdminTokenStore adminTokenStore,
                        AdminRepository adminRepository,
                        UserRepository userRepository,
                        SystemConfigRepository systemConfigRepository,
                        AiModelRepository aiModelRepository,
                        RoutingAiProvider routingAiProvider,
                        PasswordEncoder passwordEncoder,
                        ObjectMapper objectMapper) {
        this.adminProperties = adminProperties;
        this.adminTokenStore = adminTokenStore;
        this.adminRepository = adminRepository;
        this.userRepository = userRepository;
        this.systemConfigRepository = systemConfigRepository;
        this.aiModelRepository = aiModelRepository;
        this.routingAiProvider = routingAiProvider;
        this.passwordEncoder = passwordEncoder;
        this.objectMapper = objectMapper;
    }

    public AdminLoginResponse login(AdminLoginRequest request) {
        String username = normalizeAdminUsername(request.getUsername());
        AdminAccount account = adminRepository.findAdminByUsername(username);
        if (account == null || !passwordEncoder.matches(request.getPassword(), account.getPasswordHash())) {
            throw new BusinessException(ErrorCode.PASSWORD_ERROR, "管理员账号或密码错误");
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        adminTokenStore.save(token, account.getUsername(), TOKEN_TTL_MILLIS);
        return new AdminLoginResponse(token, account.getUsername());
    }

    public AdminProfileResponse profile() {
        AdminAccount account = adminRepository.firstAdmin();
        return new AdminProfileResponse(account == null ? adminProperties.getUsername() : account.getUsername());
    }

    public AdminProfileResponse updateProfile(AdminProfileUpdateRequest request) {
        AdminAccount account = adminRepository.firstAdmin();
        if (account == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "管理员账号不存在");
        }
        String username = normalizeAdminUsername(request.getUsername());
        String passwordHash = null;
        if (StringUtils.hasText(request.getNewPassword())) {
            if (!StringUtils.hasText(request.getOldPassword()) || !passwordEncoder.matches(request.getOldPassword(), account.getPasswordHash())) {
                throw new BusinessException(ErrorCode.PASSWORD_ERROR, "原密码错误");
            }
            validatePassword(request.getNewPassword());
            passwordHash = passwordEncoder.encode(request.getNewPassword());
        }
        adminRepository.updateAdminAccount(account.getId(), username, passwordHash);
        return new AdminProfileResponse(username);
    }

    public AdminDashboardStatsResponse stats() {
        return adminRepository.stats();
    }

    public PageResponse<AdminUserResponse> users(int page, int pageSize, String keyword, String identityType) {
        int safePage = safePage(page);
        int safePageSize = safePageSize(pageSize);
        String normalizedIdentityType = normalizeUserIdentityType(identityType);
        long total = adminRepository.countUsers(keyword, normalizedIdentityType);
        return new PageResponse<AdminUserResponse>(
                safePage,
                safePageSize,
                total,
                adminRepository.findUsers(keyword, normalizedIdentityType, offset(safePage, safePageSize), safePageSize)
        );
    }

    public PageResponse<AdminAgentResponse> agents(int page, int pageSize, String keyword) {
        int safePage = safePage(page);
        int safePageSize = safePageSize(pageSize);
        long total = adminRepository.countAgents(keyword);
        return new PageResponse<AdminAgentResponse>(
                safePage,
                safePageSize,
                total,
                adminRepository.findAgents(keyword, offset(safePage, safePageSize), safePageSize)
        );
    }

    public void createAgentReward(Long agentUserId, AdminAgentRewardRequest request) {
        if (agentUserId == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请选择代理");
        }
        AdminAgentResponse agent = adminRepository.findAgentById(agentUserId);
        if (agent == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "代理不存在或已过期");
        }
        BigDecimal amount = normalizeRewardAmount(request.getAmount());
        String remark = normalizeRewardRemark(request.getRemark());
        String displayName = normalizeRewardDisplayName(request.getDisplayName());
        adminRepository.saveAgentPlatformRewardTitle(displayName);
        adminRepository.createAgentReward(agentUserId, buildAgentRewardOrderNo(), amount, displayName, remark);
    }

    public void createAgentRewards(AdminAgentRewardRequest request) {
        if (request == null || request.getAllAgents() == null || request.getAllAgents() != 1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请选择代理");
        }
        BigDecimal amount = normalizeRewardAmount(request.getAmount());
        String remark = normalizeRewardRemark(request.getRemark());
        String displayName = normalizeRewardDisplayName(request.getDisplayName());
        adminRepository.saveAgentPlatformRewardTitle(displayName);
        List<Long> agentIds = adminRepository.findAllActiveAgentIds();
        if (agentIds.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "暂无可发放奖励的代理");
        }
        for (Long agentId : agentIds) {
            adminRepository.createAgentReward(agentId, buildAgentRewardOrderNo(), amount, displayName, remark);
        }
    }

    private BigDecimal normalizeRewardAmount(BigDecimal value) {
        BigDecimal amount = value == null ? BigDecimal.ZERO : value.setScale(2, BigDecimal.ROUND_HALF_UP);
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "奖励金额必须大于0");
        }
        if (amount.compareTo(new BigDecimal("999999.99")) > 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "奖励金额过大");
        }
        return amount;
    }

    private String normalizeRewardRemark(String value) {
        String remark = StringUtils.hasText(value) ? value.trim() : "";
        if (remark.length() > 60) {
            remark = remark.substring(0, 60);
        }
        return remark;
    }

    private String normalizeRewardDisplayName(String value) {
        String displayName = StringUtils.hasText(value) ? value.trim() : "平台发放奖励";
        if (displayName.length() > 20) {
            displayName = displayName.substring(0, 20);
        }
        return displayName;
    }

    public void updateAgent(Long agentUserId, AdminAgentUpdateRequest request) {
        if (agentUserId == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请选择代理");
        }
        if (request == null || request.getIsAgent() == null || request.getIsAgent() != 1) {
            adminRepository.clearAgent(agentUserId);
            return;
        }
        if (request.getAgentPackageId() == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请选择代理套餐");
        }
        AdminMemberPackageResponse agentPackage = adminRepository.findMemberPackageById(request.getAgentPackageId());
        if (agentPackage == null || !"AGENT".equalsIgnoreCase(agentPackage.getPackageType())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请选择有效代理套餐");
        }
        adminRepository.updateAgentPackage(agentUserId, agentPackage);
    }

    public AdminAgentRewardConfigResponse agentRewardConfig() {
        return adminRepository.agentRewardConfig();
    }

    public AdminAgentRewardConfigResponse updateAgentRewardConfig(AdminAgentRewardConfigRequest request) {
        AdminAgentRewardConfigResponse response = new AdminAgentRewardConfigResponse();
        List<AdminAgentRewardRule> rules = normalizeAgentRewardRules(request);
        response.setRules(rules);
        AdminAgentRewardRule first = rules.get(0);
        response.setEnabled(first.getEnabled());
        response.setCustomerThreshold(first.getCustomerThreshold());
        response.setDeveloperIncomeThreshold(first.getDeveloperIncomeThreshold());
        response.setRewardAmount(first.getRewardAmount());
        response.setDisplayName(first.getDisplayName());
        response.setRemark(first.getRemark());
        adminRepository.saveAgentRewardConfig(response);
        return response;
    }

    private List<AdminAgentRewardRule> normalizeAgentRewardRules(AdminAgentRewardConfigRequest request) {
        List<AdminAgentRewardRule> sourceRules = request == null ? null : request.getRules();
        if (sourceRules == null || sourceRules.isEmpty()) {
            sourceRules = new java.util.ArrayList<AdminAgentRewardRule>();
            AdminAgentRewardRule single = new AdminAgentRewardRule();
            single.setId("DEFAULT");
            single.setEnabled(request != null && request.getEnabled() != null && request.getEnabled() == 1 ? 1 : 0);
            single.setCustomerThreshold(request == null ? null : request.getCustomerThreshold());
            single.setDeveloperIncomeThreshold(request == null ? null : request.getDeveloperIncomeThreshold());
            single.setRewardAmount(request == null ? null : request.getRewardAmount());
            single.setDisplayName(request == null ? null : request.getDisplayName());
            single.setRemark(request == null ? null : request.getRemark());
            sourceRules.add(single);
        }
        List<AdminAgentRewardRule> rules = new java.util.ArrayList<AdminAgentRewardRule>();
        for (AdminAgentRewardRule source : sourceRules) {
            if (source == null) {
                continue;
            }
            AdminAgentRewardRule rule = new AdminAgentRewardRule();
            rule.setId(normalizeRewardRuleId(source.getId()));
            rule.setEnabled(source.getEnabled() != null && source.getEnabled() == 1 ? 1 : 0);
            int customerThreshold = source.getCustomerThreshold() == null ? 0 : source.getCustomerThreshold();
            rule.setCustomerThreshold(normalizeRewardCustomerThreshold(customerThreshold));
            BigDecimal developerIncomeThreshold = source.getDeveloperIncomeThreshold() == null ? BigDecimal.ZERO : source.getDeveloperIncomeThreshold();
            rule.setDeveloperIncomeThreshold(normalizeRewardDeveloperIncomeThreshold(developerIncomeThreshold));
            BigDecimal rewardAmount = source.getRewardAmount() == null ? BigDecimal.ZERO : source.getRewardAmount();
            rule.setRewardAmount(normalizeAutoRewardAmount(rule.getEnabled(), rewardAmount));
            rule.setDisplayName(normalizeRewardDisplayName(source.getDisplayName()));
            rule.setRemark(normalizeRewardRemark(source.getRemark()));
            rules.add(rule);
        }
        if (rules.isEmpty()) {
            AdminAgentRewardRule rule = new AdminAgentRewardRule();
            rule.setId("DEFAULT");
            rule.setEnabled(0);
            rule.setCustomerThreshold(0);
            rule.setDeveloperIncomeThreshold(BigDecimal.ZERO.setScale(2, BigDecimal.ROUND_HALF_UP));
            rule.setRewardAmount(BigDecimal.ZERO.setScale(2, BigDecimal.ROUND_HALF_UP));
            rule.setDisplayName("平台发放奖励");
            rule.setRemark("");
            rules.add(rule);
        }
        return rules;
    }

    private String normalizeRewardRuleId(String value) {
        if (StringUtils.hasText(value)) {
            String id = value.trim().replaceAll("[^A-Za-z0-9_]", "");
            if (StringUtils.hasText(id)) {
                return id.length() > 32 ? id.substring(0, 32) : id;
            }
        }
        return "RULE_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(Locale.ROOT);
    }

    private int normalizeRewardCustomerThreshold(int customerThreshold) {
        if (customerThreshold < 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "客户数门槛不能小于0");
        }
        return customerThreshold;
    }

    private BigDecimal normalizeRewardDeveloperIncomeThreshold(BigDecimal developerIncomeThreshold) {
        if (developerIncomeThreshold.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "带来收益门槛不能小于0");
        }
        return developerIncomeThreshold.setScale(2, BigDecimal.ROUND_HALF_UP);
    }

    private BigDecimal normalizeAutoRewardAmount(Integer enabled, BigDecimal rewardAmount) {
        if (enabled != null && enabled == 1 && rewardAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "启用自动奖励时，奖励金额必须大于0");
        }
        if (rewardAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "奖励金额不能小于0");
        }
        return rewardAmount.setScale(2, BigDecimal.ROUND_HALF_UP);
    }

    public PageResponse<AdminToolResponse> tools(int page, int pageSize, String keyword, String category) {
        int safePage = safePage(page);
        int safePageSize = safePageSize(pageSize);
        long total = adminRepository.countTools(keyword, category);
        return new PageResponse<AdminToolResponse>(
                safePage,
                safePageSize,
                total,
                adminRepository.findTools(keyword, category, offset(safePage, safePageSize), safePageSize)
        );
    }

    public PageResponse<AdminGenerationResponse> generations(int page, int pageSize, String keyword, String status) {
        int safePage = safePage(page);
        int safePageSize = safePageSize(pageSize);
        long total = adminRepository.countGenerations(keyword, status);
        return new PageResponse<AdminGenerationResponse>(
                safePage,
                safePageSize,
                total,
                adminRepository.findGenerations(keyword, status, offset(safePage, safePageSize), safePageSize)
        );
    }

    public Long createUser(AdminUserSaveRequest request) {
        normalizeUser(request);
        if (request.getIsMember() == null || request.getIsMember() != 1) {
            request.setRemainGenerateCount(systemConfigRepository.freeTrialGenerateCount());
        }
        if (!StringUtils.hasText(request.getPassword())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "新增用户密码不能为空");
        }
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new BusinessException(ErrorCode.USERNAME_EXISTS);
        }
        return adminRepository.createUser(request, passwordEncoder.encode(request.getPassword()));
    }

    public void updateUser(Long id, AdminUserSaveRequest request) {
        normalizeUser(request);
        String passwordHash = StringUtils.hasText(request.getPassword())
                ? passwordEncoder.encode(request.getPassword())
                : null;
        adminRepository.updateUser(id, request, passwordHash);
    }

    public void updateUserStatus(Long id, Integer status) {
        adminRepository.updateUserStatus(id, status != null && status == 1 ? 1 : 0);
    }

    @org.springframework.transaction.annotation.Transactional
    public void deleteUser(Long id) {
        adminRepository.deleteUser(id);
    }

    @org.springframework.transaction.annotation.Transactional
    public void deleteUsers(List<Long> ids) {
        validateIds(ids);
        adminRepository.deleteUsers(ids);
    }

    public Long createTool(AdminToolSaveRequest request) {
        normalizeTool(request);
        return adminRepository.createTool(request);
    }

    public void updateTool(Long id, AdminToolSaveRequest request) {
        normalizeTool(request);
        adminRepository.updateTool(id, request);
    }

    public void updateToolEnabled(Long id, Integer enabled) {
        adminRepository.updateToolEnabled(id, enabled != null && enabled == 1 ? 1 : 0);
    }

    public void deleteTool(Long id) {
        adminRepository.deleteTool(id);
    }

    public void deleteTools(List<Long> ids) {
        validateIds(ids);
        adminRepository.deleteTools(ids);
    }

    public List<AdminToolCategoryResponse> toolCategories() {
        return adminRepository.findToolCategories();
    }

    public Long createToolCategory(AdminToolCategorySaveRequest request) {
        normalizeToolCategory(request);
        return adminRepository.createToolCategory(request);
    }

    public void updateToolCategory(Long id, AdminToolCategorySaveRequest request) {
        normalizeToolCategory(request);
        adminRepository.updateToolCategory(id, request);
    }

    public void updateToolCategoryEnabled(Long id, Integer enabled) {
        adminRepository.updateToolCategoryEnabled(id, enabled != null && enabled == 1 ? 1 : 0);
    }

    public void updateToolCategoryModel(Long id, String modelCode) {
        AdminToolCategoryResponse category = adminRepository.findToolCategoryById(id);
        if (category == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "模块不存在");
        }
        String normalizedModelCode = normalizeCode(modelCode, "请选择有效模型");
        if (adminRepository.findModelByCode(normalizedModelCode) == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请选择有效模型");
        }
        adminRepository.updateToolsModelByCategory(category.getCode(), normalizedModelCode);
    }

    public void deleteToolCategory(Long id) {
        AdminToolCategoryResponse category = adminRepository.findToolCategoryById(id);
        if (category == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "模块不存在");
        }
        if (HOME_CORE_CATEGORY.equals(category.getCode())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "首页核心工具模块不能删除");
        }
        adminRepository.deleteToolCategory(id);
    }

    public List<AdminModelResponse> models() {
        return adminRepository.findModels();
    }

    public List<AdminProviderResponse> providers() {
        return adminRepository.findProviders();
    }

    public Long createProvider(AdminProviderSaveRequest request) {
        normalizeProvider(request);
        return adminRepository.createProvider(request);
    }

    public void updateProvider(Long id, AdminProviderSaveRequest request) {
        normalizeProvider(request);
        adminRepository.updateProvider(id, request);
    }

    public void deleteProvider(Long id) {
        adminRepository.deleteProvider(id);
    }

    public Long createModel(AdminModelSaveRequest request) {
        normalizeModel(request);
        return adminRepository.createModel(request);
    }

    public void updateModel(Long id, AdminModelSaveRequest request) {
        normalizeModel(request);
        adminRepository.updateModel(id, request);
    }

    public AdminModelTestResponse testModel(AdminModelSaveRequest request) {
        normalizeModel(request);
        AiModel model = buildModelForTest(request);
        try {
            AiCompletion completion = routingAiProvider.chat(model, "请回复“OK”，不要输出其他内容。");
            return new AdminModelTestResponse(true, "模型连接正常", completion.getModelName());
        } catch (BusinessException ex) {
            return new AdminModelTestResponse(false, ex.getMessage(), model.getModelName());
        } catch (Exception ex) {
            return new AdminModelTestResponse(false, "模型测试失败：" + ex.getMessage(), model.getModelName());
        }
    }

    public void updateModelEnabled(Long id, Integer enabled) {
        adminRepository.updateModelEnabled(id, enabled != null && enabled == 1 ? 1 : 0);
    }

    public void deleteModel(Long id) {
        adminRepository.deleteModel(id);
    }

    public void deleteModels(List<Long> ids) {
        validateIds(ids);
        adminRepository.deleteModels(ids);
    }

    public PageResponse<AdminMemberPackageResponse> memberPackages(int page, int pageSize, String keyword, String packageType) {
        int safePage = safePage(page);
        int safePageSize = safePageSize(pageSize);
        String normalizedType = normalizePackageType(packageType);
        long total = adminRepository.countMemberPackages(keyword, normalizedType);
        return new PageResponse<AdminMemberPackageResponse>(
                safePage,
                safePageSize,
                total,
                adminRepository.findMemberPackages(keyword, normalizedType, offset(safePage, safePageSize), safePageSize)
        );
    }

    public Long createMemberPackage(AdminMemberPackageSaveRequest request) {
        normalizeMemberPackage(request);
        return adminRepository.createMemberPackage(request);
    }

    public void updateMemberPackage(Long id, AdminMemberPackageSaveRequest request) {
        normalizeMemberPackage(request);
        adminRepository.updateMemberPackage(id, request);
    }

    public void updateMemberPackageEnabled(Long id, Integer enabled) {
        adminRepository.updateMemberPackageEnabled(id, enabled != null && enabled == 1 ? 1 : 0);
    }

    public void deleteMemberPackages(List<Long> ids) {
        validateIds(ids);
        adminRepository.deleteMemberPackages(ids);
    }

    public int freeTrialGenerateCount() {
        return systemConfigRepository.freeTrialGenerateCount();
    }

    public int updateFreeTrialGenerateCount(Integer count) {
        int normalized = Math.max(count == null ? 10 : count, 0);
        systemConfigRepository.saveFreeTrialGenerateCount(normalized);
        adminRepository.syncFreeTrialGenerateCount(normalized);
        return normalized;
    }

    public void deleteGenerations(List<Long> ids) {
        validateIds(ids);
        adminRepository.deleteGenerations(ids);
    }

    private void normalizeUser(AdminUserSaveRequest request) {
        String username = request.getUsername() == null ? "" : request.getUsername().trim().toLowerCase(Locale.ROOT);
        if (!USERNAME_PATTERN.matcher(username).matches()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "用户名需为4到20位字母、数字或下划线");
        }
        request.setUsername(username);
        if (!StringUtils.hasText(request.getNickname())) {
            request.setNickname(username);
        } else {
            request.setNickname(request.getNickname().trim());
        }
        boolean isAgent = request.getIsAgent() != null && request.getIsAgent() == 1;
        boolean isMember = !isAgent && request.getIsMember() != null && request.getIsMember() == 1;
        if (!isMember) {
            request.setMemberLevel("FREE");
            request.setMemberPackageId(null);
            request.setMemberExpireTime(null);
        } else {
            if (request.getMemberPackageId() != null) {
                AdminMemberPackageResponse memberPackage = adminRepository.findMemberPackageById(request.getMemberPackageId());
                if (memberPackage == null || !"MEMBER".equalsIgnoreCase(memberPackage.getPackageType())) {
                    throw new BusinessException(ErrorCode.BAD_REQUEST, "请选择有效会员套餐");
                }
                request.setMemberLevel(packageMemberLevel(memberPackage.getId()));
                Integer validDays = memberPackage.getValidDays();
                if (validDays == null || validDays <= 0) {
                    request.setMemberExpireTime(null);
                } else {
                    request.setMemberExpireTime(LocalDateTime.now().plusDays(validDays).format(DATE_TIME_FORMATTER));
                }
            } else {
                String memberLevel = StringUtils.hasText(request.getMemberLevel()) ? request.getMemberLevel().trim().toUpperCase(Locale.ROOT) : "VIP";
                if ("FREE".equals(memberLevel)) {
                    memberLevel = "VIP";
                }
                if (!MEMBER_LEVEL_PATTERN.matcher(memberLevel).matches()) {
                    throw new BusinessException(ErrorCode.BAD_REQUEST, "会员等级格式错误");
                }
                request.setMemberLevel(memberLevel);
                request.setMemberExpireTime(normalizeMemberExpireTime(request.getMemberExpireTime()));
            }
        }
        if (!isAgent) {
            request.setAgentLevel(null);
            request.setAgentPackageId(null);
            request.setAgentExpireTime(null);
        } else {
            if (request.getAgentPackageId() == null) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "请选择代理套餐");
            }
            AdminMemberPackageResponse agentPackage = adminRepository.findMemberPackageById(request.getAgentPackageId());
            if (agentPackage == null || !"AGENT".equalsIgnoreCase(agentPackage.getPackageType())) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "请选择有效代理套餐");
            }
            request.setAgentLevel(agentPackage.getName());
            Integer validDays = agentPackage.getValidDays();
            if (validDays == null || validDays <= 0) {
                request.setAgentExpireTime(null);
            } else {
                request.setAgentExpireTime(LocalDateTime.now().plusDays(validDays).format(DATE_TIME_FORMATTER));
            }
            syncGiftMemberFromAgentPackage(request, agentPackage);
        }
        if (request.getRemainGenerateCount() == null) {
            request.setRemainGenerateCount(0);
        }
        request.setStatus(request.getStatus() == null || request.getStatus() != 1 ? 0 : 1);
    }

    private void syncGiftMemberFromAgentPackage(AdminUserSaveRequest request, AdminMemberPackageResponse agentPackage) {
        request.setIsMember(1);
        request.setMemberPackageId(agentPackage.getId());
        request.setMemberLevel(packageMemberLevel(agentPackage.getId()));
        Integer giftMemberDays = agentPackage.getGiftMemberDays();
        if (giftMemberDays == null || giftMemberDays <= 0) {
            request.setMemberExpireTime(null);
            return;
        }
        request.setMemberExpireTime(LocalDateTime.now().plusDays(giftMemberDays).format(DATE_TIME_FORMATTER));
    }

    private String normalizeMemberExpireTime(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String normalized = value.trim();
        try {
            LocalDateTime.parse(normalized, DATE_TIME_FORMATTER);
            return normalized;
        } catch (DateTimeParseException ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "会员到期时间格式错误");
        }
    }

    private String normalizeAdminUsername(String username) {
        String normalized = username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
        if (!USERNAME_PATTERN.matcher(normalized).matches()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "管理员账号需为4到20位字母、数字或下划线");
        }
        return normalized;
    }

    private void validatePassword(String password) {
        if (!StringUtils.hasText(password) || password.length() < 8 || password.length() > 32) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "密码需为8到32位");
        }
    }

    private void normalizeMemberPackage(AdminMemberPackageSaveRequest request) {
        request.setName(trimRequired(request.getName(), "套餐名称不能为空"));
        request.setPackageType(normalizePackageType(request.getPackageType()));
        if (request.getPrice() == null || request.getPrice().signum() < 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "套餐价格不能小于0");
        }
        request.setGenerateCount(0);
        if (request.getValidDays() == null) {
            request.setValidDays(30);
        } else if (request.getValidDays() < 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "有效天数不能小于0");
        }
        if ("AGENT".equalsIgnoreCase(request.getPackageType())) {
            if (request.getGiftMemberDays() == null) {
                request.setGiftMemberDays(0);
            } else if (request.getGiftMemberDays() < 0) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "赠送会员天数不能小于0");
            }
            if (request.getCommissionRate() == null) {
                request.setCommissionRate(BigDecimal.ZERO);
            } else if (request.getCommissionRate().compareTo(BigDecimal.ZERO) < 0 || request.getCommissionRate().compareTo(new BigDecimal("100")) > 0) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "分成比例需在0到100之间");
            }
        } else {
            request.setGiftMemberDays(null);
            request.setCommissionRate(null);
        }
        if (request.getSortOrder() == null) {
            request.setSortOrder(0);
        }
        request.setBadgeText(trimText(request.getBadgeText(), 50));
        request.setRightBadgeText(trimText(request.getRightBadgeText(), 50));
        request.setEnabled(request.getEnabled() == null || request.getEnabled() != 1 ? 0 : 1);
    }

    private String normalizePackageType(String packageType) {
        String normalized = StringUtils.hasText(packageType) ? packageType.trim().toUpperCase(Locale.ROOT) : "MEMBER";
        return "AGENT".equals(normalized) ? "AGENT" : "MEMBER";
    }

    private String normalizeUserIdentityType(String identityType) {
        String normalized = StringUtils.hasText(identityType) ? identityType.trim().toUpperCase(Locale.ROOT) : "ALL";
        if ("MEMBER".equals(normalized) || "AGENT".equals(normalized) || "NON_MEMBER".equals(normalized)) {
            return normalized;
        }
        return "ALL";
    }

    private void validateIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请选择要删除的数据");
        }
    }

    private void normalizeTool(AdminToolSaveRequest request) {
        request.setCode(normalizeCode(request.getCode(), "工具编码格式错误"));
        request.setName(trimRequired(request.getName(), "工具名称不能为空"));
        request.setCategory(normalizeCode(request.getCategory(), "工具分类格式错误"));
        AdminToolCategoryResponse category = adminRepository.findToolCategoryByCode(request.getCategory());
        if (category == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请选择有效的工具模块");
        }
        if (StringUtils.hasText(request.getModelCode())) {
            request.setModelCode(normalizeCode(request.getModelCode(), "模型编码格式错误"));
        } else if (StringUtils.hasText(category.getModelCode())) {
            request.setModelCode(category.getModelCode());
        }
        if (!StringUtils.hasText(request.getInputSchema())) {
            request.setInputSchema("[]");
        }
        try {
            objectMapper.readTree(request.getInputSchema());
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "表单配置必须是合法 JSON");
        }
        request.setPromptTemplate(trimRequired(request.getPromptTemplate(), "Prompt 模板不能为空"));
        request.setEnabled(request.getEnabled() == null || request.getEnabled() != 1 ? 0 : 1);
        if (request.getSortOrder() == null) {
            request.setSortOrder(0);
        }
    }

    private void normalizeToolCategory(AdminToolCategorySaveRequest request) {
        request.setCode(normalizeCode(request.getCode(), "模块编码格式错误"));
        request.setName(trimRequired(request.getName(), "模块名称不能为空"));
        request.setDescription(StringUtils.hasText(request.getDescription()) ? request.getDescription().trim() : "");
        if (request.getSortOrder() == null) {
            request.setSortOrder(0);
        }
        request.setEnabled(request.getEnabled() == null || request.getEnabled() != 1 ? 0 : 1);
    }

    private void normalizeModel(AdminModelSaveRequest request) {
        request.setCode(normalizeCode(request.getCode(), "模型编码格式错误"));
        request.setName(trimRequired(request.getName(), "模型名称不能为空"));
        request.setProvider(normalizeCode(request.getProvider(), "模型供应商格式错误"));
        request.setModelName(trimRequired(request.getModelName(), "供应商模型名不能为空"));
        AdminProviderResponse provider = adminRepository.findProviderByCode(request.getProvider());
        if (provider == null || provider.getEnabled() == null || provider.getEnabled() != 1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请选择有效的模型供应商");
        }
        if (!StringUtils.hasText(request.getBaseUrl()) && StringUtils.hasText(provider.getBaseUrl())) {
            request.setBaseUrl(provider.getBaseUrl());
        }
        if (!StringUtils.hasText(request.getApiKeyEnv()) && StringUtils.hasText(provider.getApiKeyEnv())) {
            request.setApiKeyEnv(provider.getApiKeyEnv());
        }
        request.setBaseUrl(StringUtils.hasText(request.getBaseUrl()) ? request.getBaseUrl().trim() : "");
        request.setApiKey(StringUtils.hasText(request.getApiKey()) ? request.getApiKey().trim() : "");
        if (StringUtils.hasText(request.getApiKeyEnv())) {
            request.setApiKeyEnv(normalizeCode(request.getApiKeyEnv(), "密钥环境变量名格式错误"));
        } else {
            request.setApiKeyEnv("");
        }
        if (request.getTemperature() != null && (request.getTemperature() < 0 || request.getTemperature() > 2)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "温度需在 0 到 2 之间");
        }
        if (request.getMaxTokens() != null && (request.getMaxTokens() < 1 || request.getMaxTokens() > 32000)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "最大 token 需在 1 到 32000 之间");
        }
        request.setSystemPrompt(StringUtils.hasText(request.getSystemPrompt()) ? request.getSystemPrompt().trim() : "");
        request.setEnabled(request.getEnabled() == null || request.getEnabled() != 1 ? 0 : 1);
        if (request.getSortOrder() == null) {
            request.setSortOrder(0);
        }
    }

    private AiModel buildModelForTest(AdminModelSaveRequest request) {
        AiModel stored = request.getId() == null ? null : aiModelRepository.findById(request.getId());
        AiModel model = new AiModel();
        model.setCode(request.getCode());
        model.setName(request.getName());
        model.setProvider(request.getProvider());
        model.setModelName(request.getModelName());
        model.setBaseUrl(request.getBaseUrl());
        model.setApiKey(request.getApiKey());
        if (!StringUtils.hasText(model.getApiKey()) && stored != null) {
            model.setApiKey(stored.getApiKey());
        }
        model.setApiKeyEnv(request.getApiKeyEnv());
        model.setTemperature(request.getTemperature());
        model.setMaxTokens(Math.min(request.getMaxTokens() == null ? 128 : request.getMaxTokens(), 512));
        model.setSystemPrompt(request.getSystemPrompt());
        model.setSortOrder(request.getSortOrder());
        model.setEnabled(request.getEnabled());
        return model;
    }

    private void normalizeProvider(AdminProviderSaveRequest request) {
        request.setCode(normalizeCode(request.getCode(), "供应商编码格式错误"));
        request.setName(trimRequired(request.getName(), "供应商名称不能为空"));
        request.setBaseUrl(StringUtils.hasText(request.getBaseUrl()) ? request.getBaseUrl().trim() : "");
        if (StringUtils.hasText(request.getApiKeyEnv())) {
            request.setApiKeyEnv(normalizeCode(request.getApiKeyEnv(), "密钥环境变量名格式错误"));
        } else {
            request.setApiKeyEnv("");
        }
        request.setEnabled(request.getEnabled() == null || request.getEnabled() != 1 ? 0 : 1);
        if (request.getSortOrder() == null) {
            request.setSortOrder(0);
        }
    }

    private String normalizeCode(String value, String message) {
        String code = value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
        if (!CODE_PATTERN.matcher(code).matches()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, message);
        }
        return code;
    }

    private String packageMemberLevel(Long packageId) {
        return "PACKAGE_" + packageId;
    }

    private String trimRequired(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, message);
        }
        return value.trim();
    }

    private String trimText(String value, int maxLength) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        String trimmed = value.trim();
        return trimmed.length() > maxLength ? trimmed.substring(0, maxLength) : trimmed;
    }

    private int safePage(int page) {
        return Math.max(page, 1);
    }

    private int safePageSize(int pageSize) {
        if (pageSize <= 0) {
            return 10;
        }
        return Math.min(pageSize, 100);
    }

    private int offset(int page, int pageSize) {
        return (page - 1) * pageSize;
    }

    private String buildAgentRewardOrderNo() {
        return "JL" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
    }
}
