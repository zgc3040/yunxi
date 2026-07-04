package com.yunxi.ai.module.auth;

import com.yunxi.ai.common.api.ApiResult;
import com.yunxi.ai.module.auth.dto.AccountStatusResponse;
import com.yunxi.ai.module.auth.dto.AuthResponse;
import com.yunxi.ai.module.auth.dto.CaptchaResponse;
import com.yunxi.ai.module.auth.dto.EmailRegisterRequest;
import com.yunxi.ai.module.auth.dto.LoginRequest;
import com.yunxi.ai.module.auth.dto.MobileLoginRequest;
import com.yunxi.ai.module.auth.dto.MobileRegisterRequest;
import com.yunxi.ai.module.auth.dto.MobileResetPasswordRequest;
import com.yunxi.ai.module.auth.dto.PasswordPublicKeyResponse;
import com.yunxi.ai.module.auth.dto.RegisterRequest;
import com.yunxi.ai.module.auth.dto.ResetPasswordRequest;
import com.yunxi.ai.module.auth.dto.SendEmailCodeRequest;
import com.yunxi.ai.module.auth.dto.SendSmsCodeRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final CaptchaService captchaService;
    private final AuthService authService;
    private final PasswordCryptoService passwordCryptoService;

    public AuthController(CaptchaService captchaService, AuthService authService, PasswordCryptoService passwordCryptoService) {
        this.captchaService = captchaService;
        this.authService = authService;
        this.passwordCryptoService = passwordCryptoService;
    }

    @GetMapping("/captcha")
    public ApiResult<CaptchaResponse> captcha() {
        return ApiResult.ok(captchaService.createCaptcha());
    }

    @GetMapping("/password-public-key")
    public ApiResult<PasswordPublicKeyResponse> passwordPublicKey() {
        return ApiResult.ok(new PasswordPublicKeyResponse("RSA-OAEP-256", passwordCryptoService.publicKeyBase64()));
    }

    @PostMapping("/register")
    public ApiResult<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResult.ok(authService.register(request));
    }

    @PostMapping("/email/register-code")
    public ApiResult<Void> sendEmailRegisterCode(@Valid @RequestBody SendEmailCodeRequest request) {
        authService.sendEmailRegisterCode(request);
        return ApiResult.ok(null);
    }

    @PostMapping("/email/reset-password-code")
    public ApiResult<Void> sendResetPasswordCode(@Valid @RequestBody SendEmailCodeRequest request) {
        authService.sendResetPasswordCode(request);
        return ApiResult.ok(null);
    }

    @PostMapping("/sms/login-code")
    public ApiResult<Void> sendSmsLoginCode(@Valid @RequestBody SendSmsCodeRequest request) {
        authService.sendSmsLoginCode(request);
        return ApiResult.ok(null);
    }

    @PostMapping("/sms/register-code")
    public ApiResult<Void> sendSmsRegisterCode(@Valid @RequestBody SendSmsCodeRequest request) {
        authService.sendSmsRegisterCode(request);
        return ApiResult.ok(null);
    }

    @PostMapping("/sms/reset-password-code")
    public ApiResult<Void> sendSmsResetPasswordCode(@Valid @RequestBody SendSmsCodeRequest request) {
        authService.sendSmsResetPasswordCode(request);
        return ApiResult.ok(null);
    }

    @PostMapping("/reset-password")
    public ApiResult<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ApiResult.ok(null);
    }

    @PostMapping("/mobile/reset-password")
    public ApiResult<Void> mobileResetPassword(@Valid @RequestBody MobileResetPasswordRequest request) {
        authService.mobileResetPassword(request);
        return ApiResult.ok(null);
    }

    @PostMapping("/email/register")
    public ApiResult<AuthResponse> emailRegister(@Valid @RequestBody EmailRegisterRequest request) {
        return ApiResult.ok(authService.emailRegister(request));
    }

    @PostMapping("/login")
    public ApiResult<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResult.ok(authService.login(request));
    }

    @PostMapping("/mobile/login")
    public ApiResult<AuthResponse> mobileLogin(@Valid @RequestBody MobileLoginRequest request) {
        return ApiResult.ok(authService.mobileLogin(request));
    }

    @PostMapping("/mobile/register")
    public ApiResult<AuthResponse> mobileRegister(@Valid @RequestBody MobileRegisterRequest request) {
        return ApiResult.ok(authService.mobileRegister(request));
    }

    @GetMapping("/account-status")
    public ApiResult<AccountStatusResponse> accountStatus(@RequestParam String account) {
        return ApiResult.ok(authService.accountStatus(account));
    }

    @PostMapping("/logout")
    public ApiResult<Void> logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
        authService.logout(authorization);
        return ApiResult.ok(null);
    }
}
