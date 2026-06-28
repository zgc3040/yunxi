package com.yunxi.one.admin;

import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.security.IpBanService;
import com.yunxi.one.common.security.RequireAdmin;
import com.yunxi.one.common.security.UserContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/ip-bans")
@RequireAdmin
public class AdminIpBanController {

    private final IpBanService ipBanService;

    public AdminIpBanController(IpBanService ipBanService) {
        this.ipBanService = ipBanService;
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> listBans(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        List<Map<String, Object>> items = ipBanService.listBans(page, pageSize);
        long total = ipBanService.countBans();
        return ApiResponse.ok(Map.of("items", items, "total", total, "page", page, "pageSize", pageSize));
    }

    @GetMapping("/search")
    public ApiResponse<Map<String, Object>> searchByIp(@RequestParam String ip) {
        List<Map<String, Object>> items = ipBanService.listBansByIp(ip);
        return ApiResponse.ok(Map.of("items", items, "total", items.size()));
    }

    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> stats() {
        long totalBans = ipBanService.countBans();
        long activeBans = ipBanService.countActiveBans();
        return ApiResponse.ok(Map.of("totalBans", totalBans, "activeBans", activeBans));
    }

    @PostMapping("/ban")
    public ApiResponse<Void> banIp(@RequestBody Map<String, String> body) {
        String ip = body.get("ip");
        String reason = body.getOrDefault("reason", "管理员手动封禁");
        if (ip == null || ip.isBlank()) {
            return ApiResponse.error(40001, "IP 地址不能为空");
        }
        String adminName = UserContextHolder.get().map(u -> u.getPhone()).orElse("admin");
        ipBanService.manualBan(ip.trim(), reason, adminName);
        return ApiResponse.ok();
    }

    @PostMapping("/unban")
    public ApiResponse<Void> unbanIp(@RequestBody Map<String, String> body) {
        String ip = body.get("ip");
        if (ip == null || ip.isBlank()) {
            return ApiResponse.error(40001, "IP 地址不能为空");
        }
        ipBanService.unban(ip.trim());
        return ApiResponse.ok();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteBan(@PathVariable Long id) {
        ipBanService.deleteBan(id);
        return ApiResponse.ok();
    }
}
