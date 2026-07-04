package com.yunxi.ai.module.admin;

import com.yunxi.ai.common.api.ApiResult;
import com.yunxi.ai.module.admin.dto.AdminDashboardStatsResponse;
import com.yunxi.ai.module.admin.dto.AdminAgentResponse;
import com.yunxi.ai.module.admin.dto.AdminAgentRewardConfigRequest;
import com.yunxi.ai.module.admin.dto.AdminAgentRewardConfigResponse;
import com.yunxi.ai.module.admin.dto.AdminAgentRewardRequest;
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
import com.yunxi.ai.module.admin.dto.BatchIdsRequest;
import com.yunxi.ai.module.generation.dto.PageResponse;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @PostMapping("/auth/login")
    public ApiResult<AdminLoginResponse> login(@Valid @RequestBody AdminLoginRequest request) {
        return ApiResult.ok(adminService.login(request));
    }

    @GetMapping("/auth/profile")
    public ApiResult<AdminProfileResponse> profile() {
        return ApiResult.ok(adminService.profile());
    }

    @PutMapping("/auth/profile")
    public ApiResult<AdminProfileResponse> updateProfile(@Valid @RequestBody AdminProfileUpdateRequest request) {
        return ApiResult.ok(adminService.updateProfile(request));
    }

    @GetMapping("/dashboard/stats")
    public ApiResult<AdminDashboardStatsResponse> stats() {
        return ApiResult.ok(adminService.stats());
    }

    @GetMapping("/users")
    public ApiResult<PageResponse<AdminUserResponse>> users(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String identityType) {
        return ApiResult.ok(adminService.users(page, pageSize, keyword, identityType));
    }

    @GetMapping("/agents")
    public ApiResult<PageResponse<AdminAgentResponse>> agents(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword) {
        return ApiResult.ok(adminService.agents(page, pageSize, keyword));
    }

    @GetMapping("/agents/reward-config")
    public ApiResult<AdminAgentRewardConfigResponse> agentRewardConfig() {
        return ApiResult.ok(adminService.agentRewardConfig());
    }

    @PutMapping("/agents/reward-config")
    public ApiResult<AdminAgentRewardConfigResponse> updateAgentRewardConfig(@RequestBody AdminAgentRewardConfigRequest request) {
        return ApiResult.ok(adminService.updateAgentRewardConfig(request));
    }

    @PutMapping("/agents/{id}")
    public ApiResult<Void> updateAgent(@PathVariable Long id, @RequestBody AdminAgentUpdateRequest request) {
        adminService.updateAgent(id, request);
        return ApiResult.ok(null);
    }

    @PostMapping("/agents/{id}/rewards")
    public ApiResult<Void> createAgentReward(@PathVariable Long id, @Valid @RequestBody AdminAgentRewardRequest request) {
        adminService.createAgentReward(id, request);
        return ApiResult.ok(null);
    }

    @PostMapping("/agents/rewards")
    public ApiResult<Void> createAgentRewards(@Valid @RequestBody AdminAgentRewardRequest request) {
        adminService.createAgentRewards(request);
        return ApiResult.ok(null);
    }

    @PostMapping("/users")
    public ApiResult<Long> createUser(@Valid @RequestBody AdminUserSaveRequest request) {
        return ApiResult.ok(adminService.createUser(request));
    }

    @PutMapping("/users/{id}")
    public ApiResult<Void> updateUser(@PathVariable Long id, @Valid @RequestBody AdminUserSaveRequest request) {
        adminService.updateUser(id, request);
        return ApiResult.ok(null);
    }

    @PatchMapping("/users/{id}/status")
    public ApiResult<Void> updateUserStatus(@PathVariable Long id, @RequestBody Map<String, Integer> request) {
        adminService.updateUserStatus(id, request.get("status"));
        return ApiResult.ok(null);
    }

    @DeleteMapping("/users/{id}")
    public ApiResult<Void> deleteUser(@PathVariable Long id) {
        adminService.deleteUser(id);
        return ApiResult.ok(null);
    }

    @PostMapping("/users/batch-delete")
    public ApiResult<Void> deleteUsers(@Valid @RequestBody BatchIdsRequest request) {
        adminService.deleteUsers(request.getIds());
        return ApiResult.ok(null);
    }

    @GetMapping("/tools")
    public ApiResult<PageResponse<AdminToolResponse>> tools(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category) {
        return ApiResult.ok(adminService.tools(page, pageSize, keyword, category));
    }

    @PostMapping("/tools")
    public ApiResult<Long> createTool(@Valid @RequestBody AdminToolSaveRequest request) {
        return ApiResult.ok(adminService.createTool(request));
    }

    @PutMapping("/tools/{id}")
    public ApiResult<Void> updateTool(@PathVariable Long id, @Valid @RequestBody AdminToolSaveRequest request) {
        adminService.updateTool(id, request);
        return ApiResult.ok(null);
    }

    @PatchMapping("/tools/{id}/enabled")
    public ApiResult<Void> updateToolEnabled(@PathVariable Long id, @RequestBody Map<String, Integer> request) {
        adminService.updateToolEnabled(id, request.get("enabled"));
        return ApiResult.ok(null);
    }

    @DeleteMapping("/tools/{id}")
    public ApiResult<Void> deleteTool(@PathVariable Long id) {
        adminService.deleteTool(id);
        return ApiResult.ok(null);
    }

    @PostMapping("/tools/batch-delete")
    public ApiResult<Void> deleteTools(@Valid @RequestBody BatchIdsRequest request) {
        adminService.deleteTools(request.getIds());
        return ApiResult.ok(null);
    }

    @GetMapping("/tool-categories")
    public ApiResult<List<AdminToolCategoryResponse>> toolCategories() {
        return ApiResult.ok(adminService.toolCategories());
    }

    @PostMapping("/tool-categories")
    public ApiResult<Long> createToolCategory(@Valid @RequestBody AdminToolCategorySaveRequest request) {
        return ApiResult.ok(adminService.createToolCategory(request));
    }

    @PutMapping("/tool-categories/{id}")
    public ApiResult<Void> updateToolCategory(@PathVariable Long id, @Valid @RequestBody AdminToolCategorySaveRequest request) {
        adminService.updateToolCategory(id, request);
        return ApiResult.ok(null);
    }

    @PatchMapping("/tool-categories/{id}/enabled")
    public ApiResult<Void> updateToolCategoryEnabled(@PathVariable Long id, @RequestBody Map<String, Integer> request) {
        adminService.updateToolCategoryEnabled(id, request.get("enabled"));
        return ApiResult.ok(null);
    }

    @PatchMapping("/tool-categories/{id}/model")
    public ApiResult<Void> updateToolCategoryModel(@PathVariable Long id, @RequestBody Map<String, String> request) {
        adminService.updateToolCategoryModel(id, request.get("modelCode"));
        return ApiResult.ok(null);
    }

    @DeleteMapping("/tool-categories/{id}")
    public ApiResult<Void> deleteToolCategory(@PathVariable Long id) {
        adminService.deleteToolCategory(id);
        return ApiResult.ok(null);
    }

    @GetMapping("/models")
    public ApiResult<List<AdminModelResponse>> models() {
        return ApiResult.ok(adminService.models());
    }

    @GetMapping("/providers")
    public ApiResult<List<AdminProviderResponse>> providers() {
        return ApiResult.ok(adminService.providers());
    }

    @PostMapping("/providers")
    public ApiResult<Long> createProvider(@Valid @RequestBody AdminProviderSaveRequest request) {
        return ApiResult.ok(adminService.createProvider(request));
    }

    @PutMapping("/providers/{id}")
    public ApiResult<Void> updateProvider(@PathVariable Long id, @Valid @RequestBody AdminProviderSaveRequest request) {
        adminService.updateProvider(id, request);
        return ApiResult.ok(null);
    }

    @DeleteMapping("/providers/{id}")
    public ApiResult<Void> deleteProvider(@PathVariable Long id) {
        adminService.deleteProvider(id);
        return ApiResult.ok(null);
    }

    @PostMapping("/models")
    public ApiResult<Long> createModel(@Valid @RequestBody AdminModelSaveRequest request) {
        return ApiResult.ok(adminService.createModel(request));
    }

    @PostMapping("/models/test")
    public ApiResult<AdminModelTestResponse> testModel(@Valid @RequestBody AdminModelSaveRequest request) {
        return ApiResult.ok(adminService.testModel(request));
    }

    @PutMapping("/models/{id}")
    public ApiResult<Void> updateModel(@PathVariable Long id, @Valid @RequestBody AdminModelSaveRequest request) {
        adminService.updateModel(id, request);
        return ApiResult.ok(null);
    }

    @PatchMapping("/models/{id}/enabled")
    public ApiResult<Void> updateModelEnabled(@PathVariable Long id, @RequestBody Map<String, Integer> request) {
        adminService.updateModelEnabled(id, request.get("enabled"));
        return ApiResult.ok(null);
    }

    @DeleteMapping("/models/{id}")
    public ApiResult<Void> deleteModel(@PathVariable Long id) {
        adminService.deleteModel(id);
        return ApiResult.ok(null);
    }

    @PostMapping("/models/batch-delete")
    public ApiResult<Void> deleteModels(@Valid @RequestBody BatchIdsRequest request) {
        adminService.deleteModels(request.getIds());
        return ApiResult.ok(null);
    }

    @GetMapping("/members/packages")
    public ApiResult<PageResponse<AdminMemberPackageResponse>> memberPackages(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "MEMBER") String packageType) {
        return ApiResult.ok(adminService.memberPackages(page, pageSize, keyword, packageType));
    }

    @PostMapping("/members/packages")
    public ApiResult<Long> createMemberPackage(@Valid @RequestBody AdminMemberPackageSaveRequest request) {
        return ApiResult.ok(adminService.createMemberPackage(request));
    }

    @PutMapping("/members/packages/{id}")
    public ApiResult<Void> updateMemberPackage(@PathVariable Long id, @Valid @RequestBody AdminMemberPackageSaveRequest request) {
        adminService.updateMemberPackage(id, request);
        return ApiResult.ok(null);
    }

    @PatchMapping("/members/packages/{id}/enabled")
    public ApiResult<Void> updateMemberPackageEnabled(@PathVariable Long id, @RequestBody Map<String, Integer> request) {
        adminService.updateMemberPackageEnabled(id, request.get("enabled"));
        return ApiResult.ok(null);
    }

    @PostMapping("/members/packages/batch-delete")
    public ApiResult<Void> deleteMemberPackages(@Valid @RequestBody BatchIdsRequest request) {
        adminService.deleteMemberPackages(request.getIds());
        return ApiResult.ok(null);
    }

    @GetMapping("/members/free-trial")
    public ApiResult<Map<String, Integer>> freeTrialGenerateCount() {
        return ApiResult.ok(java.util.Collections.singletonMap("count", adminService.freeTrialGenerateCount()));
    }

    @PutMapping("/members/free-trial")
    public ApiResult<Map<String, Integer>> updateFreeTrialGenerateCount(@RequestBody Map<String, Integer> request) {
        int count = adminService.updateFreeTrialGenerateCount(request.get("count"));
        return ApiResult.ok(java.util.Collections.singletonMap("count", count));
    }

    @GetMapping("/generations")
    public ApiResult<PageResponse<AdminGenerationResponse>> generations(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        return ApiResult.ok(adminService.generations(page, pageSize, keyword, status));
    }

    @PostMapping("/generations/batch-delete")
    public ApiResult<Void> deleteGenerations(@Valid @RequestBody BatchIdsRequest request) {
        adminService.deleteGenerations(request.getIds());
        return ApiResult.ok(null);
    }
}
