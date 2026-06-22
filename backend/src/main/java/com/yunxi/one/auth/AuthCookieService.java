package com.yunxi.one.auth;

import com.yunxi.one.common.security.AuthTokenResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.security.SecureRandom;
import java.util.Base64;

@Component
public class AuthCookieService {
    public static final String CSRF_COOKIE = "XSRF-TOKEN";
    private static final SecureRandom RANDOM = new SecureRandom();
    private final AuthProperties properties;

    public AuthCookieService(AuthProperties properties) {
        this.properties = properties;
    }

    public void writeUserToken(HttpServletRequest request, HttpServletResponse response, String token) {
        writeToken(request, response, AuthTokenResolver.USER_TOKEN_COOKIE, token);
    }

    public void writeAdminToken(HttpServletRequest request, HttpServletResponse response, String token) {
        writeToken(request, response, AuthTokenResolver.ADMIN_TOKEN_COOKIE, token);
    }

    public void clearUserToken(HttpServletRequest request, HttpServletResponse response) {
        clearToken(request, response, AuthTokenResolver.USER_TOKEN_COOKIE);
    }

    public void clearAdminToken(HttpServletRequest request, HttpServletResponse response) {
        clearToken(request, response, AuthTokenResolver.ADMIN_TOKEN_COOKIE);
    }

    private void writeToken(HttpServletRequest request, HttpServletResponse response, String name, String token) {
        response.addHeader(HttpHeaders.SET_COOKIE, baseCookie(request, name, token)
                .maxAge(Duration.ofSeconds(properties.getAuth().getTokenExpireSeconds()))
                .build()
                .toString());
        byte[] csrfBytes = new byte[32];
        RANDOM.nextBytes(csrfBytes);
        response.addHeader(HttpHeaders.SET_COOKIE, csrfCookie(request,
                Base64.getUrlEncoder().withoutPadding().encodeToString(csrfBytes))
                .maxAge(Duration.ofSeconds(properties.getAuth().getTokenExpireSeconds()))
                .build()
                .toString());
    }

    private void clearToken(HttpServletRequest request, HttpServletResponse response, String name) {
        response.addHeader(HttpHeaders.SET_COOKIE, baseCookie(request, name, "")
                .maxAge(Duration.ZERO)
                .build()
                .toString());
        response.addHeader(HttpHeaders.SET_COOKIE, csrfCookie(request, "")
                .maxAge(Duration.ZERO)
                .build()
                .toString());
    }

    private ResponseCookie.ResponseCookieBuilder baseCookie(HttpServletRequest request, String name, String value) {
        return ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(request.isSecure())
                .sameSite("Lax")
                .path("/");
    }

    private ResponseCookie.ResponseCookieBuilder csrfCookie(HttpServletRequest request, String value) {
        return ResponseCookie.from(CSRF_COOKIE, value)
                .httpOnly(false)
                .secure(request.isSecure())
                .sameSite("Lax")
                .path("/");
    }
}
