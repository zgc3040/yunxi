package com.yunxi.one.admin.audit;

import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.security.RequireAdmin;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/audit")
@RequireAdmin
public class AdminAuditController {

    private final ContentAuditService auditService;

    public AdminAuditController(ContentAuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping("/logs")
    public ApiResponse<Map<String, Object>> listLogs(
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) String contentType,
            @RequestParam(required = false) String auditResult,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int offset,
            @RequestParam(defaultValue = "20") int limit) {
        return ApiResponse.ok(auditService.listAuditLogs(userId, contentType, auditResult, keyword, offset, limit));
    }

    @GetMapping("/sensitive-words")
    public ApiResponse<List<Map<String, Object>>> listSensitiveWords(
            @RequestParam(required = false) String category) {
        return ApiResponse.ok(auditService.listSensitiveWords(category));
    }

    @PostMapping("/sensitive-words")
    public ApiResponse<Void> addSensitiveWord(@RequestBody Map<String, String> body) {
        auditService.addSensitiveWord(body.get("word"), body.get("category"));
        return ApiResponse.ok(null);
    }

    @DeleteMapping("/sensitive-words/{id}")
    public ApiResponse<Void> deleteSensitiveWord(@PathVariable Long id) {
        auditService.deleteSensitiveWord(id);
        return ApiResponse.ok(null);
    }

    @DeleteMapping("/logs/{id}")
    public ApiResponse<Void> deleteAuditLog(@PathVariable Long id) {
        auditService.deleteAuditLog(id);
        return ApiResponse.ok(null);
    }

    @DeleteMapping("/logs")
    public ApiResponse<Void> batchDeleteAuditLogs(@RequestBody Map<String, List<Long>> body) {
        auditService.batchDeleteAuditLogs(body.get("ids"));
        return ApiResponse.ok(null);
    }

    @PutMapping("/sensitive-words/{id}/toggle")
    public ApiResponse<Void> toggleSensitiveWord(@PathVariable Long id, @RequestBody Map<String, Boolean> body) {
        auditService.toggleSensitiveWord(id, Boolean.TRUE.equals(body.get("enabled")));
        return ApiResponse.ok(null);
    }

    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> getStats(
            @RequestParam(required = false) String userId) {
        Map<String, Object> stats = new java.util.LinkedHashMap<>();
        stats.put("totalViolations", userId != null && !userId.isBlank()
                ? auditService.getViolationCount(Long.parseLong(userId)) : 0);
        return ApiResponse.ok(stats);
    }
}
