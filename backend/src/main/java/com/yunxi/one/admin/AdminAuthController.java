package com.yunxi.one.admin;

import com.yunxi.one.auth.AuthService;
import com.yunxi.one.auth.AuthCookieService;
import com.yunxi.one.auth.dto.AdminAccountSecurityRequest;
import com.yunxi.one.auth.dto.AdminLoginRequest;
import com.yunxi.one.auth.dto.AdminLoginResponse;
import com.yunxi.one.auth.dto.UserView;
import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.security.AuthTokenResolver;
import com.yunxi.one.common.security.RequireAdmin;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/auth")
public class AdminAuthController {

    private final AuthService authService;
    private final AuthCookieService cookieService;
    private final AuthTokenResolver tokenResolver;

    public AdminAuthController(AuthService authService, AuthCookieService cookieService,
                               AuthTokenResolver tokenResolver) {
        this.authService = authService;
        this.cookieService = cookieService;
        this.tokenResolver = tokenResolver;
    }

    @PostMapping("/login")
    public ApiResponse<AdminLoginResponse> login(@Valid @RequestBody AdminLoginRequest request,
                                                 HttpServletRequest servletRequest, HttpServletResponse response) {
        AdminLoginResponse loginResponse = authService.adminLogin(request.getUsername(), request.getPassword());
        cookieService.writeAdminToken(servletRequest, response, loginResponse.getToken());
        return ApiResponse.ok(loginResponse);
    }

    @GetMapping("/me")
    @RequireAdmin
    public ApiResponse<UserView> me(HttpServletRequest request) {
        return ApiResponse.ok(authService.requireCurrentUser(tokenResolver.resolveAdmin(request)));
    }

    @PostMapping("/account-security")
    @RequireAdmin
    public ApiResponse<UserView> updateAccountSecurity(@Valid @RequestBody AdminAccountSecurityRequest request,
                                                       HttpServletRequest servletRequest,
                                                       HttpServletResponse response) {
        UserView updated = authService.updateAdminAccountSecurity(tokenResolver.resolveAdmin(servletRequest),
                request.getUsername(), request.getOldPassword(), request.getNewPassword(),
                request.getConfirmPassword());
        cookieService.clearAdminToken(servletRequest, response);
        return ApiResponse.ok(updated);
    }

    @PostMapping("/logout")
    @RequireAdmin
    public ApiResponse<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        authService.logout(tokenResolver.resolveAdmin(request));
        cookieService.clearAdminToken(request, response);
        return ApiResponse.ok();
    }
}
