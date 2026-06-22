package com.yunxi.one.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class CsrfCookieInterceptorTest {

    private final CsrfCookieInterceptor interceptor = new CsrfCookieInterceptor(new ObjectMapper());

    @Test
    void rejectsCookieAuthenticatedWriteWithoutCsrfHeader() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/user/auth/profile");
        request.setCookies(new Cookie(AuthTokenResolver.USER_TOKEN_COOKIE, "session-token"));
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThat(interceptor.preHandle(request, response, new Object())).isFalse();
        assertThat(response.getStatus()).isEqualTo(403);
    }

    @Test
    void acceptsMatchingDoubleSubmitToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/user/auth/profile");
        request.setCookies(
                new Cookie(AuthTokenResolver.USER_TOKEN_COOKIE, "session-token"),
                new Cookie("XSRF-TOKEN", "csrf-token"));
        request.addHeader(CsrfCookieInterceptor.CSRF_HEADER, "csrf-token");

        assertThat(interceptor.preHandle(request, new MockHttpServletResponse(), new Object())).isTrue();
    }

    @Test
    void keepsBearerClientsCompatible() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/user/auth/profile");
        request.addHeader("Authorization", "Bearer api-token");

        assertThat(interceptor.preHandle(request, new MockHttpServletResponse(), new Object())).isTrue();
    }

    @Test
    void allowsPublicLoginEvenWhenStaleCookieExists() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/user/auth/login");
        request.setCookies(new Cookie(AuthTokenResolver.USER_TOKEN_COOKIE, "stale-token"));

        assertThat(interceptor.preHandle(request, new MockHttpServletResponse(), new Object())).isTrue();
    }
}
