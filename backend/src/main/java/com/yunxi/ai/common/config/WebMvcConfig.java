package com.yunxi.ai.common.config;

import com.yunxi.ai.common.security.AuthInterceptor;
import com.yunxi.ai.module.admin.AdminAuthInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;
    private final AdminAuthInterceptor adminAuthInterceptor;

    public WebMvcConfig(AuthInterceptor authInterceptor, AdminAuthInterceptor adminAuthInterceptor) {
        this.authInterceptor = authInterceptor;
        this.adminAuthInterceptor = adminAuthInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns(
                        "/api/auth/logout",
                        "/api/user/profile",
                        "/api/user/password",
                        "/api/user/nickname",
                        "/api/user/username",
                        "/api/user/avatar",
                        "/api/user/email-code",
                        "/api/user/email/unbind-code",
                        "/api/user/email",
                        "/api/user/mobile-code",
                        "/api/user/mobile",
                        "/api/user/alipay-account",
                        "/api/user/agent/invite",
                        "/api/user/agent/income",
                        "/api/user/agent/fans",
                        "/api/user/agent/customers",
                        "/api/user/agent/reward-orders",
                        "/api/user/withdrawals",
                        "/api/payment/orders",
                        "/api/payment/orders/**",
                        "/api/ai/generate",
                        "/api/ai/generate/stream",
                        "/api/history/**"
                );

        registry.addInterceptor(adminAuthInterceptor)
                .addPathPatterns("/api/admin/**")
                .excludePathPatterns("/api/admin/auth/login");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path uploadRoot = Paths.get(System.getProperty("user.dir"), "uploads").toAbsolutePath().normalize();
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(uploadRoot.toUri().toString());
    }
}
