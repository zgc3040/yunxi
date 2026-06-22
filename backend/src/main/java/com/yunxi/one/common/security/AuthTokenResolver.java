package com.yunxi.one.common.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

@Component
public class AuthTokenResolver {
    public static final String USER_TOKEN_COOKIE = "yunxi_token";
    public static final String ADMIN_TOKEN_COOKIE = "yunxi_admin_token";

    /**
     * Resolve token for user-facing endpoints. Prefers user token cookie over admin token.
     */
    public String resolve(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")) {
            return authorization.substring(7);
        }
        String userToken = resolveCookie(request, USER_TOKEN_COOKIE);
        if (userToken != null) {
            return userToken;
        }
        return resolveCookie(request, ADMIN_TOKEN_COOKIE);
    }

    /**
     * Resolve token for admin endpoints. Prefers admin token cookie over user token.
     */
    public String resolveAdmin(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")) {
            return authorization.substring(7);
        }
        String adminToken = resolveCookie(request, ADMIN_TOKEN_COOKIE);
        if (adminToken != null) {
            return adminToken;
        }
        return resolveCookie(request, USER_TOKEN_COOKIE);
    }

    private String resolveCookie(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (name.equals(cookie.getName()) && cookie.getValue() != null && !cookie.getValue().isBlank()) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
