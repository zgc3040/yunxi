package com.yunxi.one.admin.model;

import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.security.RequireAdmin;
import com.yunxi.one.model.ActiveModelService;
import com.yunxi.one.model.ModelConfig;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/active-model")
@RequireAdmin
public class AdminActiveModelController {
    private final ActiveModelService activeModelService;

    public AdminActiveModelController(ActiveModelService activeModelService) {
        this.activeModelService = activeModelService;
    }

    @GetMapping
    public ApiResponse<ActiveModelView> getActiveModel() {
        ModelConfig current = activeModelService.currentModel();
        if (current == null) {
            return ApiResponse.ok(new ActiveModelView(null, List.of()));
        }
        List<SafeModelView> safePool = activeModelService.pool().stream()
                .map(SafeModelView::from)
                .toList();
        return ApiResponse.ok(new ActiveModelView(current.modelKey(), safePool));
    }

    @PostMapping("/switch")
    public ApiResponse<ActiveModelView> switchModel(@Valid @RequestBody SwitchModelRequest request) {
        activeModelService.setActiveModelKey(request.getModelKey());
        return getActiveModel();
    }

    @PostMapping("/refresh")
    public ApiResponse<ActiveModelView> refreshPool() {
        activeModelService.refreshModelPool();
        return getActiveModel();
    }

    public record ActiveModelView(String activeModelKey, List<SafeModelView> pool) {
    }

    public static class SwitchModelRequest {
        @NotBlank
        private String modelKey;

        public String getModelKey() { return modelKey; }
        public void setModelKey(String modelKey) { this.modelKey = modelKey; }
    }
}