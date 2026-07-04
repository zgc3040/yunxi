package com.yunxi.ai.common.security;

import org.springframework.util.StringUtils;

public final class AuthTokenResolver {

    private static final String BEARER_PREFIX = "Bearer ";

    private AuthTokenResolver() {
    }

    public static String resolve(String authorization) {
        if (!StringUtils.hasText(authorization)) {
            return null;
        }
        String value = authorization.trim();
        if (value.startsWith(BEARER_PREFIX)) {
            return value.substring(BEARER_PREFIX.length()).trim();
        }
        return value;
    }
}
