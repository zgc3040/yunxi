package com.yunxi.ai.module.generation;

import com.yunxi.ai.common.api.ApiResult;
import com.yunxi.ai.module.generation.dto.GenerationRecordDetailResponse;
import com.yunxi.ai.module.generation.dto.GenerationRecordSummaryResponse;
import com.yunxi.ai.module.generation.dto.PageResponse;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/history")
public class HistoryController {

    private final HistoryService historyService;

    public HistoryController(HistoryService historyService) {
        this.historyService = historyService;
    }

    @GetMapping
    public ApiResult<PageResponse<GenerationRecordSummaryResponse>> page(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "pageSize", defaultValue = "20") int pageSize) {
        return ApiResult.ok(historyService.page(page, pageSize));
    }

    @GetMapping("/{id}")
    public ApiResult<GenerationRecordDetailResponse> detail(@PathVariable Long id) {
        return ApiResult.ok(historyService.detail(id));
    }

    @DeleteMapping("/{id}")
    public ApiResult<Void> delete(@PathVariable Long id) {
        historyService.delete(id);
        return ApiResult.ok(null);
    }
}
