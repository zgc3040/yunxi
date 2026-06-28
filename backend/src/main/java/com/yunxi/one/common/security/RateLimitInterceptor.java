package com.yunxi.one.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.quota.MembershipService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    private final ObjectMapper objectMapper;
    private final RateLimitService rateLimitService;
    private final MembershipService membershipService;
    private final IpBanService ipBanService;

    @Value("${app.rate-limit.ip-requests-per-minute:300}")
    private int ipRequestsPerMinute;
    @Value("${app.rate-limit.user-requests-per-minute:480}")
    private int userRequestsPerMinute;
    @Value("${app.rate-limit.vip-requests-per-minute:960}")
    private int vipRequestsPerMinute;
    @Value("${app.rate-limit.public-requests-per-minute:60}")
    private int publicRequestsPerMinute;
    @Value("${app.rate-limit.admin-user-list-per-minute:30}")
    private int adminUserListPerMinute;
    @Value("${app.rate-limit.admin-user-detail-per-minute:20}")
    private int adminUserDetailPerMinute;
    @Value("${app.rate-limit.admin-login-ip-attempts-per-10-minutes:10}")
    private int adminLoginIpAttemptsPerTenMinutes;

    public RateLimitInterceptor(ObjectMapper objectMapper, RateLimitService rateLimitService,
                                 MembershipService membershipService, IpBanService ipBanService) {
        this.objectMapper = objectMapper;
        this.rateLimitService = rateLimitService;
        this.membershipService = membershipService;
        this.ipBanService = ipBanService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String method = request.getMethod();
        String uri = request.getRequestURI();
        if ("OPTIONS".equalsIgnoreCase(method) || "/api/health".equals(uri)
                || uri.startsWith("/api/public/payment/")) {
            return true;
        }

        String ip = normalizeAddress(request.getRemoteAddr());

        // IP 封禁检查（最高优先级）
        if (ipBanService.isBanned(ip)) {
            response.setStatus(403);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write(objectMapper.writeValueAsString(
                    ApiResponse.error(40310, "您的 IP 已被封禁")));
            return false;
        }

        if (!allow("global:ip:" + ip, ipRequestsPerMinute, Duration.ofMinutes(1), response)) {
            ipBanService.recordViolationAndMaybeAutoBan(ip);
            return false;
        }
        if (uri.startsWith("/api/public/")
                && !allow("public:ip:" + ip, publicRequestsPerMinute, Duration.ofMinutes(1), response)) {
            ipBanService.recordViolationAndMaybeAutoBan(ip);
            return false;
        }
        if ("POST".equalsIgnoreCase(method) && "/api/user/auth/sms-code".equals(uri)
                && !allow("sms:ip:" + ip, 10, Duration.ofMinutes(10), response)) {
            ipBanService.recordViolationAndMaybeAutoBan(ip);
            return false;
        }
        if ("GET".equalsIgnoreCase(method) && uri.startsWith("/api/public/captcha")
                && !allow("captcha:ip:" + ip, 10, Duration.ofMinutes(5), response)) {
            ipBanService.recordViolationAndMaybeAutoBan(ip);
            return false;
        }
        if ("POST".equalsIgnoreCase(method) && "/api/user/auth/login".equals(uri)
                && !allow("login:ip:" + ip, 20, Duration.ofMinutes(10), response)) {
            ipBanService.recordViolationAndMaybeAutoBan(ip);
            return false;
        }
        if ("POST".equalsIgnoreCase(method) && "/api/admin/auth/login".equals(uri)
                && !allow("admin-login:ip:" + ip, adminLoginIpAttemptsPerTenMinutes,
                Duration.ofMinutes(10), response)) {
            ipBanService.recordViolationAndMaybeAutoBan(ip);
            return false;
        }

        Long userId = UserContextHolder.get().map(CurrentUser::getUserId).orElse(null);
        if (userId != null) {
            int userLimit = resolveUserLimit(userId);
            if (!allow("global:user:" + userId, userLimit, Duration.ofMinutes(1), response)) {
                return false;
            }
        }
        if ("GET".equalsIgnoreCase(method) && "/api/admin/users".equals(uri)) {
            return allow("admin-users:list:user:" + userId, adminUserListPerMinute,
                    Duration.ofMinutes(1), response);
        }
        if ("GET".equalsIgnoreCase(method) && uri.matches("/api/admin/users/\\d+")) {
            return allow("admin-users:detail:user:" + userId, adminUserDetailPerMinute,
                    Duration.ofMinutes(1), response);
        }
        return true;
    }

    private int resolveUserLimit(Long userId) {
        try {
            Integer planTurns = membershipService.getUserContextTurns(userId);
            // 有会员套餐且设置了对话轮数 → VIP 限流
            if (planTurns != null && planTurns > 0) {
                return vipRequestsPerMinute;
            }
        } catch (Exception ignored) {
        }
        return userRequestsPerMinute;
    }

    private boolean allow(String key, int limit, Duration window, HttpServletResponse response) throws Exception {
        if (rateLimitService.tryAcquire(key, Math.max(1, limit), window)) {
            return true;
        }
        response.setStatus(429);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setHeader("Retry-After", String.valueOf(Math.max(1, window.toSeconds())));
        response.getWriter().write(objectMapper.writeValueAsString(
                ApiResponse.error(42901, "请求过于频繁，请稍后再试")));
        return false;
    }

    private static String normalizeAddress(String address) {
        return address == null || address.isBlank() ? "unknown" : address.trim();
    }
}
