package com.yunxi.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunxi.ai.module.auth.store.CaptchaStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("dev")
@AutoConfigureMockMvc
@SpringBootTest
class HistoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CaptchaStore captchaStore;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void useMockModel() {
        jdbcTemplate.update("UPDATE ai_tool SET model_code = 'MOCK_DEFAULT' WHERE code = 'ARTICLE_REWRITE'");
    }

    @Test
    void historyRejectsMissingToken() throws Exception {
        mockMvc.perform(get("/api/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void canListViewAndDeleteOwnRecord() throws Exception {
        String username = uniqueUsername();
        deleteUserData(username);

        String token = registerAndGetToken(username);
        long recordId = generateAndGetRecordId(token);

        mockMvc.perform(get("/api/history")
                        .header("Authorization", "Bearer " + token)
                        .param("page", "1")
                        .param("pageSize", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.total", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.records[*].id", hasItem((int) recordId)))
                .andExpect(jsonPath("$.data.records[*].status", hasItem("SUCCESS")));

        mockMvc.perform(get("/api/history/" + recordId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.id").value(recordId))
                .andExpect(jsonPath("$.data.outputContent").isNotEmpty())
                .andExpect(jsonPath("$.data.modelName").value("mock-ai-provider"));

        mockMvc.perform(delete("/api/history/" + recordId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        mockMvc.perform(get("/api/history/" + recordId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(404));

        deleteUserData(username);
    }

    @Test
    void cannotViewAnotherUsersRecord() throws Exception {
        String owner = uniqueUsername();
        String another = uniqueUsername();
        deleteUserData(owner);
        deleteUserData(another);

        String ownerToken = registerAndGetToken(owner);
        String anotherToken = registerAndGetToken(another);
        long recordId = generateAndGetRecordId(ownerToken);

        mockMvc.perform(get("/api/history/" + recordId)
                        .header("Authorization", "Bearer " + anotherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(404));

        deleteUserData(owner);
        deleteUserData(another);
    }

    private long generateAndGetRecordId(String token) throws Exception {
        Map<String, Object> input = new LinkedHashMap<String, Object>();
        input.put("content", "这是一段历史记录测试文章。");
        input.put("style", "公众号");

        Map<String, Object> request = new LinkedHashMap<String, Object>();
        request.put("toolCode", "ARTICLE_REWRITE");
        request.put("input", input);

        String response = mockMvc.perform(post("/api/ai/generate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode root = objectMapper.readTree(response);
        return root.get("data").get("recordId").asLong();
    }

    private String registerAndGetToken(String username) throws Exception {
        captchaStore.save("reg-" + username, "A7K9", 60_000);
        Map<String, String> registerRequest = new LinkedHashMap<String, String>();
        registerRequest.put("username", username);
        registerRequest.put("password", "abc123456");
        registerRequest.put("confirmPassword", "abc123456");
        registerRequest.put("captchaId", "reg-" + username);
        registerRequest.put("captchaCode", "a7k9");

        String response = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn()
                .getResponse()
                .getContentAsString();

        return objectMapper.readTree(response).get("data").get("token").asText();
    }

    private String uniqueUsername() {
        return "u" + Long.toString(System.nanoTime(), 36);
    }

    private void deleteUserData(String username) {
        Long userId = queryUserId(username);
        if (userId != null) {
            jdbcTemplate.update("DELETE FROM ai_generation_record WHERE user_id = ?", userId);
        }
        jdbcTemplate.update("DELETE FROM sys_user WHERE username = ?", username);
    }

    private Long queryUserId(String username) {
        java.util.List<Long> ids = jdbcTemplate.query(
                "SELECT id FROM sys_user WHERE username = ?",
                (rs, rowNum) -> rs.getLong("id"),
                username
        );
        return ids.isEmpty() ? null : ids.get(0);
    }
}
