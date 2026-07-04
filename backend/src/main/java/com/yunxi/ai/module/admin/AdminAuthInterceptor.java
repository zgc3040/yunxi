package com.yunxi.ai.module.admin;

import com.yunxi.ai.common.api.ErrorCode;
import com.yunxi.ai.common.exception.BusinessException;
import com.yunxi.ai.common.security.AuthTokenResolver;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@Component
public class AdminAuthInterceptor implements HandlerInterceptor {

    private final AdminTokenStore adminTokenStore;

    public AdminAuthInterceptor(AdminTokenStore adminTokenStore) {
        this.adminTokenStore = adminTokenStore;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String token = AuthTokenResolver.resolve(request.getHeader("Authorization"));
        if (!StringUtils.hasText(token) || adminTokenStore.get(token) == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return true;
    }
}
