package com.yunxi.one.auth;

import com.yunxi.one.auth.dto.ChangePhoneVerifyRequest;
import com.yunxi.one.auth.dto.LoginRequest;
import com.yunxi.one.auth.dto.LoginResponse;
import com.yunxi.one.auth.dto.SendSmsCodeRequest;
import com.yunxi.one.auth.dto.SendSmsCodeResponse;
import com.yunxi.one.auth.dto.UpdateUserProfileRequest;
import com.yunxi.one.auth.dto.UserView;
import com.yunxi.one.captcha.CaptchaService;
import com.yunxi.one.common.api.ApiResponse;
import com.yunxi.one.common.api.BusinessException;
import com.yunxi.one.common.security.AuthTokenResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PutMapping;

@RestController
@RequestMapping("/api/user/auth")
public class AuthController {

    private final AuthService authService;
    private final AuthCookieService cookieService;
    private final AuthTokenResolver tokenResolver;
    private final CaptchaService captchaService;

    public AuthController(AuthService authService, AuthCookieService cookieService,
                          AuthTokenResolver tokenResolver, CaptchaService captchaService) {
        this.authService = authService;
        this.cookieService = cookieService;
        this.tokenResolver = tokenResolver;
        this.captchaService = captchaService;
    }

    @PostMapping("/sms-code")
    public ApiResponse<SendSmsCodeResponse> sendSmsCode(@Valid @RequestBody SendSmsCodeRequest request,
                                                         HttpServletRequest servletRequest) {
        String userAgent = servletRequest.getHeader("User-Agent");
        // Desktop browsers require captcha; mobile apps/wechat skip
        if (!CaptchaService.isMobileDevice(userAgent)) {
            String clientIp = servletRequest.getRemoteAddr();
            if (captchaService.isIpBlocked(clientIp)) {
                throw new BusinessException(40017, "验证失败次数过多，请稍后再试");
            }
            if (!captchaService.verify(request.getCaptchaId(), request.getCaptchaX(), clientIp)) {
                throw new BusinessException(40016, "请正确完成滑动验证");
            }
        }
        return ApiResponse.ok(authService.sendSmsCode(request.getPhone()));
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest servletRequest,
                                            HttpServletResponse response) {
        LoginResponse loginResponse = authService.login(request.getPhone(), request.getCode(), request.getInviteCode());
        cookieService.writeUserToken(servletRequest, response, loginResponse.getToken());
        return ApiResponse.ok(loginResponse);
    }

    @GetMapping("/me")
    public ApiResponse<UserView> me(HttpServletRequest request) {
        return ApiResponse.ok(authService.requireCurrentUser(tokenResolver.resolve(request)));
    }

    @PostMapping("/profile")
    public ApiResponse<UserView> updateProfile(@Valid @RequestBody UpdateUserProfileRequest request,
                                               HttpServletRequest servletRequest) {
        return ApiResponse.ok(authService.updateUserProfile(tokenResolver.resolve(servletRequest),
                request.getNickname()));
    }

    @PutMapping("/youth-mode")
    public ApiResponse<UserView> toggleYouthMode(@RequestParam boolean enabled,
                                                  HttpServletRequest servletRequest) {
        return ApiResponse.ok(authService.toggleYouthMode(tokenResolver.resolve(servletRequest), enabled));
    }

    @PutMapping("/sticker-enabled")
    public ApiResponse<UserView> toggleStickerEnabled(@RequestParam boolean enabled,
                                                       HttpServletRequest servletRequest) {
        return ApiResponse.ok(authService.toggleStickerEnabled(tokenResolver.resolve(servletRequest), enabled));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        authService.logout(tokenResolver.resolve(request));
        cookieService.clearUserToken(request, response);
        return ApiResponse.ok();
    }

    @PostMapping("/change-phone/sms-code")
    public ApiResponse<SendSmsCodeResponse> sendChangePhoneSmsCode(@Valid @RequestBody SendSmsCodeRequest request) {
        return ApiResponse.ok(authService.sendChangePhoneCode(request.getPhone()));
    }

    @PostMapping("/change-phone")
    public ApiResponse<UserView> changePhone(HttpServletRequest request,
                                              @Valid @RequestBody ChangePhoneVerifyRequest verifyRequest) {
        return ApiResponse.ok(authService.changePhone(tokenResolver.resolve(request),
                verifyRequest.getPhone(), verifyRequest.getCode()));
    }
}
