package com.yunxi.one.auth.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LoginResponseSerializationTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void doesNotSerializeUserToken() throws Exception {
        String json = objectMapper.writeValueAsString(new LoginResponse("user-secret", false, null, null));

        assertThat(json).doesNotContain("user-secret", "token");
    }

    @Test
    void doesNotSerializeAdminToken() throws Exception {
        String json = objectMapper.writeValueAsString(new AdminLoginResponse("admin-secret", null));

        assertThat(json).doesNotContain("admin-secret", "token");
    }
}
