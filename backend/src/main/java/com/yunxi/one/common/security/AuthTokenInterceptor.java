package com.yunxi.one.common.security;

import com.yunxi.one.auth.AuthService;
import com.yunxi.one.auth.domain.UserAccount;
import com.yunxi.one.common.api.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthTokenInterceptor implements HandlerInterceptor {

    private final AuthService authService;
    private final AuthTokenResolver tokenResolver;

    public AuthTokenInterceptor(AuthService authService, AuthTokenResolver tokenResolver) {
        this.authService = authService;
        this.tokenResolver = tokenResolver;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String path = request.getRequestURI();
        String token;
        if (path.startsWith("/api/admin/")) {
            token = tokenResolver.resolveAdmin(request);
        } else {
            token = tokenResolver.resolve(request);
        }
        authService.findUserByToken(token).ifPresent(user -> {
            if (!user.isAdmin() && user.getStatus() == 0) {
                throw new BusinessException(40080, "账号已封禁，请联系客服");
            }
            UserContextHolder.set(toCurrentUser(user));
        });
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContextHolder.clear();
    }

    private CurrentUser toCurrentUser(UserAccount user) {
        return new CurrentUser(user.getId(), user.getRole(), user.getPhone());
    }

}
