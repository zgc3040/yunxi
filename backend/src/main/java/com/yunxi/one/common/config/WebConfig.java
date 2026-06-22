package com.yunxi.one.common.config;

import com.yunxi.one.common.security.AdminRequiredInterceptor;
import com.yunxi.one.common.security.AuthTokenInterceptor;
import com.yunxi.one.common.security.CsrfCookieInterceptor;
import com.yunxi.one.common.security.RateLimitInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.util.List;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private static final String AVATAR_DIR = System.getProperty("app.upload.avatar-dir",
            System.getProperty("user.dir") + "/uploads/avatars");

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path avatarPath = Path.of(AVATAR_DIR);
        registry.addResourceHandler("/uploads/avatars/**")
                .addResourceLocations("file:" + avatarPath.toAbsolutePath() + "/");
    }

    private final AdminRequiredInterceptor adminRequiredInterceptor;
    private final AuthTokenInterceptor authTokenInterceptor;
    private final CsrfCookieInterceptor csrfCookieInterceptor;
    private final RateLimitInterceptor rateLimitInterceptor;

    @Value("${app.cors.allowed-origins:}")
    private List<String> allowedOrigins;

    public WebConfig(AdminRequiredInterceptor adminRequiredInterceptor, AuthTokenInterceptor authTokenInterceptor,
                     CsrfCookieInterceptor csrfCookieInterceptor, RateLimitInterceptor rateLimitInterceptor) {
        this.adminRequiredInterceptor = adminRequiredInterceptor;
        this.authTokenInterceptor = authTokenInterceptor;
        this.csrfCookieInterceptor = csrfCookieInterceptor;
        this.rateLimitInterceptor = rateLimitInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(csrfCookieInterceptor).order(0);
        registry.addInterceptor(authTokenInterceptor).order(1);
        registry.addInterceptor(rateLimitInterceptor).order(2);
        registry.addInterceptor(adminRequiredInterceptor).order(3);
    }

    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();
        if (allowedOrigins != null && !allowedOrigins.isEmpty()
                && allowedOrigins.stream().anyMatch(origin -> origin != null && !origin.isBlank())) {
            config.setAllowedOrigins(allowedOrigins);
        } else {
            // Same-origin requests do not need CORS. Keep cross-origin access disabled by default.
            config.setAllowedOrigins(List.of());
        }
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Content-Type", "Authorization", "X-XSRF-TOKEN",
                "X-Requested-With", "Accept", "Origin", "Cache-Control"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return new CorsFilter(source);
    }
}
