package com.yunxi.one.auth;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class AuthCookieServiceTest {

    @Test
    void writesHttpOnlyAuthCookieAndReadableCsrfCookie() {
        AuthProperties properties = new AuthProperties();
        properties.getAuth().setTokenExpireSeconds(3600);
        AuthCookieService service = new AuthCookieService(properties);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSecure(true);
        MockHttpServletResponse response = new MockHttpServletResponse();

        service.writeAdminToken(request, response, "secret-token");

        assertThat(response.getHeaders("Set-Cookie")).anySatisfy(cookie -> {
            assertThat(cookie).startsWith("yunxi_admin_token=secret-token");
            assertThat(cookie).contains("HttpOnly", "Secure", "SameSite=Lax");
        }).anySatisfy(cookie -> {
            assertThat(cookie).startsWith("XSRF-TOKEN=");
            assertThat(cookie).doesNotContain("HttpOnly");
            assertThat(cookie).contains("Secure", "SameSite=Lax");
        });
    }
}
