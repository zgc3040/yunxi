package com.yunxi.one.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunxi.one.quota.MembershipService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RateLimitInterceptorTest {

    private RateLimitService service;
    private MembershipService membershipService;
    private IpBanService ipBanService;
    private RateLimitInterceptor interceptor;

    @BeforeEach
    void setUp() {
        service = mock(RateLimitService.class);
        membershipService = mock(MembershipService.class);
        ipBanService = mock(IpBanService.class);
        when(service.tryAcquire(anyString(), anyInt(), any(Duration.class))).thenReturn(true);
        when(ipBanService.isBanned(anyString())).thenReturn(false);
        interceptor = new RateLimitInterceptor(new ObjectMapper(), service, membershipService, ipBanService);
        ReflectionTestUtils.setField(interceptor, "ipRequestsPerMinute", 300);
        ReflectionTestUtils.setField(interceptor, "userRequestsPerMinute", 480);
        ReflectionTestUtils.setField(interceptor, "vipRequestsPerMinute", 960);
        ReflectionTestUtils.setField(interceptor, "publicRequestsPerMinute", 60);
        ReflectionTestUtils.setField(interceptor, "adminUserListPerMinute", 30);
        ReflectionTestUtils.setField(interceptor, "adminUserDetailPerMinute", 20);
        ReflectionTestUtils.setField(interceptor, "adminLoginIpAttemptsPerTenMinutes", 10);
    }

    @AfterEach
    void tearDown() {
        UserContextHolder.clear();
    }

    @Test
    void ignoresSpoofedForwardedHeaderAndUsesResolvedRemoteAddress() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/user/subscriptions/orders");
        request.setRemoteAddr("203.0.113.9");
        request.addHeader("X-Forwarded-For", "1.1.1.1");

        assertThat(interceptor.preHandle(request, new MockHttpServletResponse(), new Object())).isTrue();

        verify(service).tryAcquire(eq("global:ip:203.0.113.9"), eq(300), any(Duration.class));
        verify(service, never()).tryAcquire(contains("1.1.1.1"), anyInt(), any(Duration.class));
    }

    @Test
    void excludesSignedPaymentCallbacksFromGenericRateLimit() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/public/payment/wxpay/notify");

        assertThat(interceptor.preHandle(request, new MockHttpServletResponse(), new Object())).isTrue();

        verifyNoInteractions(service);
    }

    @Test
    void limitsAdminUserListsByAdministratorAccount() throws Exception {
        UserContextHolder.set(new CurrentUser(8L, UserRole.ADMIN, null));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/admin/users");
        request.setRemoteAddr("203.0.113.9");

        assertThat(interceptor.preHandle(request, new MockHttpServletResponse(), new Object())).isTrue();

        verify(service).tryAcquire(eq("admin-users:list:user:8"), eq(30), any(Duration.class));
    }

    @Test
    void limitsAdminLoginAttemptsByRemoteAddress() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/admin/auth/login");
        request.setRemoteAddr("203.0.113.10");

        assertThat(interceptor.preHandle(request, new MockHttpServletResponse(), new Object())).isTrue();

        verify(service).tryAcquire(eq("admin-login:ip:203.0.113.10"), eq(10), eq(Duration.ofMinutes(10)));
    }
}
