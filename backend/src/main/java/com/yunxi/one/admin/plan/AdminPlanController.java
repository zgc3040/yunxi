package com.yunxi.one.admin.plan;

import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.model.PageQuery;
import com.yunxi.one.common.model.PageResult;
import com.yunxi.one.common.security.RequireAdmin;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/plans")
@RequireAdmin
public class AdminPlanController {
    private final AdminPlanService planService;

    public AdminPlanController(AdminPlanService planService) {
        this.planService = planService;
    }

    @GetMapping
    public ApiResponse<PageResult<PlanView>> listPlans(@Valid PageQuery query,
                                                       @RequestParam(required = false) String planType,
                                                       @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(planService.listPlans(query, planType, keyword));
    }

    @PostMapping
    public ApiResponse<PlanView> createPlan(@Valid @RequestBody SavePlanRequest request) {
        return ApiResponse.ok(planService.createPlan(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<PlanView> updatePlan(@PathVariable Long id, @Valid @RequestBody SavePlanRequest request) {
        return ApiResponse.ok(planService.updatePlan(id, request));
    }

    @PutMapping("/{id}/enabled")
    public ApiResponse<Void> updateEnabled(@PathVariable Long id, @RequestBody UpdatePlanStatusRequest request) {
        planService.updateEnabled(id, request.getEnabled());
        return ApiResponse.ok();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deletePlan(@PathVariable Long id) {
        planService.deletePlan(id);
        return ApiResponse.ok();
    }
}
