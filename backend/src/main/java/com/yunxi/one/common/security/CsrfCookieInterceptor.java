package com.yunxi.one.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunxi.one.auth.AuthCookieService;
import com.yunxi.one.common.api.ApiResponse;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Set;

@Component
public class CsrfCookieInterceptor implements HandlerInterceptor {

    public static final String CSRF_HEADER = "X-XSRF-TOKEN";
    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");
    private static final Set<String> PUBLIC_POST_PATHS = Set.of(
            "/api/user/auth/login", "/api/user/auth/sms-code", "/api/admin/auth/login",
            "/api/public/payment/alipay/notify",
            "/api/public/payment/wxpay/notify");
    private final ObjectMapper objectMapper;

    public CsrfCookieInterceptor(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (SAFE_METHODS.contains(request.getMethod()) || PUBLIC_POST_PATHS.contains(request.getRequestURI())
                || hasBearerToken(request) || !hasAuthCookie(request)) {
            return true;
        }
        String cookieToken = cookieValue(request, AuthCookieService.CSRF_COOKIE);
        String headerToken = request.getHeader(CSRF_HEADER);
        if (constantTimeEquals(cookieToken, headerToken)) {
            return true;
        }
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(ApiResponse.error(40004, "CSRF validation failed")));
        return false;
    }

    private static boolean hasBearerToken(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        return authorization != null && authorization.startsWith("Bearer ");
    }

    private static boolean hasAuthCookie(HttpServletRequest request) {
        return cookieValue(request, AuthTokenResolver.USER_TOKEN_COOKIE) != null
                || cookieValue(request, AuthTokenResolver.ADMIN_TOKEN_COOKIE) != null;
    }

    private static String cookieValue(HttpServletRequest request, String name) {
        if (request.getCookies() == null) {
            return null;
        }
        for (Cookie cookie : request.getCookies()) {
            if (name.equals(cookie.getName()) && cookie.getValue() != null && !cookie.getValue().isBlank()) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private static boolean constantTimeEquals(String left, String right) {
        if (left == null || right == null) {
            return false;
        }
        return MessageDigest.isEqual(left.getBytes(StandardCharsets.UTF_8), right.getBytes(StandardCharsets.UTF_8));
    }
}
