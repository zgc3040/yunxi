package com.yunxi.one.admin.log;

import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.security.RequireAdmin;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/error-logs")
@RequireAdmin
public class AdminErrorLogController {
    private final SystemErrorLogService errorLogService;

    public AdminErrorLogController(SystemErrorLogService errorLogService) {
        this.errorLogService = errorLogService;
    }

    @GetMapping
    public ApiResponse<ErrorLogPage> listErrors(@RequestParam(required = false) String source,
                                                @RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) String startDate,
                                                @RequestParam(required = false) String endDate,
                                                @RequestParam(defaultValue = "0") int offset,
                                                @RequestParam(defaultValue = "20") int limit) {
        List<SystemErrorLogService.ErrorLogView> items = errorLogService.listErrors(source, keyword, startDate, endDate, offset, limit);
        int total = errorLogService.countErrors(source, keyword, startDate, endDate);
        return ApiResponse.ok(new ErrorLogPage(items, total));
    }

    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> getStats() {
        return ApiResponse.ok(errorLogService.getStats());
    }

    @PostMapping("/report")
    public ApiResponse<Void> reportError(@Valid @RequestBody ReportErrorRequest request) {
        errorLogService.logError("frontend", request.getErrorType(), request.getMessage(),
                request.getStackTrace(), request.getRequestUrl());
        return ApiResponse.ok();
    }

    @DeleteMapping
    public ApiResponse<Void> clearErrors() {
        errorLogService.clearErrors();
        return ApiResponse.ok();
    }

    public record ErrorLogPage(List<SystemErrorLogService.ErrorLogView> items, int total) {
    }

    public static class ReportErrorRequest {
        @Size(max = 200)
        private String errorType;
        @Size(max = 5000)
        private String message;
        @Size(max = 5000)
        private String stackTrace;
        @Size(max = 500)
        private String requestUrl;

        public String getErrorType() { return errorType; }
        public void setErrorType(String errorType) { this.errorType = errorType; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public String getStackTrace() { return stackTrace; }
        public void setStackTrace(String stackTrace) { this.stackTrace = stackTrace; }
        public String getRequestUrl() { return requestUrl; }
        public void setRequestUrl(String requestUrl) { this.requestUrl = requestUrl; }
    }
}