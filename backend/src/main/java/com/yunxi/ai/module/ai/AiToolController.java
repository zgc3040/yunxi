package com.yunxi.ai.module.ai;

import com.yunxi.ai.common.api.ApiResult;
import com.yunxi.ai.module.ai.dto.AiToolResponse;
import com.yunxi.ai.module.ai.dto.TemplateGroupResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class AiToolController {

    private final AiToolService aiToolService;

    public AiToolController(AiToolService aiToolService) {
        this.aiToolService = aiToolService;
    }

    @GetMapping("/ai/tools")
    public ApiResult<List<AiToolResponse>> homeTools() {
        return ApiResult.ok(aiToolService.homeTools());
    }

    @GetMapping("/ai/tools/{toolCode}")
    public ApiResult<AiToolResponse> toolDetail(@PathVariable String toolCode) {
        return ApiResult.ok(aiToolService.toolDetail(toolCode));
    }

    @GetMapping("/templates/groups")
    public ApiResult<List<TemplateGroupResponse>> templateGroups(
            @RequestParam(value = "keyword", required = false) String keyword) {
        return ApiResult.ok(aiToolService.templateGroups(keyword));
    }

    @GetMapping("/templates/{toolCode}")
    public ApiResult<AiToolResponse> templateDetail(@PathVariable String toolCode) {
        return ApiResult.ok(aiToolService.templateDetail(toolCode));
    }
}
