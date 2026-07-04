package com.yunxi.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunxi.ai.module.auth.store.CaptchaStore;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.HashMap;
import java.util.Map;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("dev")
@AutoConfigureMockMvc
@SpringBootTest
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CaptchaStore captchaStore;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void captchaReturnsImageBase64() throws Exception {
        mockMvc.perform(get("/api/auth/captcha"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.captchaId").isNotEmpty())
                .andExpect(jsonPath("$.data.imageBase64", startsWith("data:image/png;base64,")));
    }

    @Test
    void registerKeepsUsernameButUsernameLoginIsRejected() throws Exception {
        String username = uniqueUsername();
        String password = "abc123456";
        deleteUser(username);

        captchaStore.save("reg-" + username, "A7K9", 60_000);
        Map<String, String> registerRequest = new HashMap<String, String>();
        registerRequest.put("username", username);
        registerRequest.put("password", password);
        registerRequest.put("confirmPassword", password);
        registerRequest.put("captchaId", "reg-" + username);
        registerRequest.put("captchaCode", "a7k9");
        int freeTrialCount = currentFreeTrialCount();

        String registerResponse = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.user.username").value(username))
                .andExpect(jsonPath("$.data.user.remainGenerateCount").value(freeTrialCount))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String registerToken = objectMapper.readTree(registerResponse).get("data").get("token").asText();
        mockMvc.perform(get("/api/user/profile")
                        .header("Authorization", "Bearer " + registerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.username").value(username));

        captchaStore.save("login-" + username, "B8M2", 60_000);
        Map<String, String> loginRequest = new HashMap<String, String>();
        loginRequest.put("username", username);
        loginRequest.put("password", password);
        loginRequest.put("captchaId", "login-" + username);
        loginRequest.put("captchaCode", "b8m2");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("仅支持邮箱或手机号登录"));

        deleteUser(username);
    }

    @Test
    void registerRejectsWrongCaptcha() throws Exception {
        Map<String, String> request = new HashMap<String, String>();
        request.put("username", uniqueUsername());
        request.put("password", "abc123456");
        request.put("confirmPassword", "abc123456");
        request.put("captchaId", "missing-captcha");
        request.put("captchaCode", "wrong");

        String response = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(10005))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode root = objectMapper.readTree(response);
        assert root.get("data").isNull();
    }

    @Test
    void protectedProfileRejectsMissingToken() throws Exception {
        mockMvc.perform(get("/api/user/profile"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.message").value("请先登录"));
    }

    @Test
    void userCenterIsPublicAndReturnsMenus() throws Exception {
        mockMvc.perform(get("/api/user/center"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.menus").isArray())
                .andExpect(jsonPath("$.data.menus[0].name").isNotEmpty());
    }

    @Test
    void userCenterReturnsActiveAgentState() throws Exception {
        String username = uniqueUsername();
        String password = "abc123456";
        deleteUser(username);

        captchaStore.save("reg-agent-" + username, "A7K9", 60_000);
        Map<String, String> registerRequest = new HashMap<String, String>();
        registerRequest.put("username", username);
        registerRequest.put("password", password);
        registerRequest.put("confirmPassword", password);
        registerRequest.put("captchaId", "reg-agent-" + username);
        registerRequest.put("captchaCode", "a7k9");

        String registerResponse = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode data = objectMapper.readTree(registerResponse).get("data");
        String token = data.get("token").asText();
        Long userId = data.get("user").get("id").asLong();
        jdbcTemplate.update("UPDATE sys_user SET agent_level = ?, agent_expire_time = NULL WHERE id = ?", "初级代理", userId);

        mockMvc.perform(get("/api/user/center")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.agent.active").value(1))
                .andExpect(jsonPath("$.data.agent.level").value("初级代理"))
                .andExpect(jsonPath("$.data.agent.totalCustomers").value(0));

        deleteUser(username);
    }

    private String uniqueUsername() {
        return "u" + Long.toString(System.nanoTime(), 36);
    }

    private void deleteUser(String username) {
        jdbcTemplate.update("DELETE FROM sys_user WHERE username = ?", username);
    }

    private int currentFreeTrialCount() {
        String value = jdbcTemplate.queryForObject(
                "SELECT config_value FROM app_config WHERE config_key = 'free_trial_generate_count'",
                String.class
        );
        return value == null ? 10 : Integer.parseInt(value);
    }
}
