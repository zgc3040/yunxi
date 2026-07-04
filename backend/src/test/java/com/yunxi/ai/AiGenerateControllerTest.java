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

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("dev")
@AutoConfigureMockMvc
@SpringBootTest
class AiGenerateControllerTest {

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
    void generateRejectsMissingToken() throws Exception {
        Map<String, Object> request = generateRequest();

        mockMvc.perform(post("/api/ai/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.message").value("请先登录"));
    }

    @Test
    void generateCreatesRecordAndConsumesCount() throws Exception {
        String username = uniqueUsername();
        deleteUserData(username);

        String token = registerAndGetToken(username);
        Long userId = jdbcTemplate.queryForObject(
                "SELECT id FROM sys_user WHERE username = ?",
                Long.class,
                username
        );
        Integer initialRemainCount = jdbcTemplate.queryForObject(
                "SELECT remain_generate_count FROM sys_user WHERE id = ?",
                Integer.class,
                userId
        );
        if (initialRemainCount == null || initialRemainCount <= 0) {
            initialRemainCount = 1;
            jdbcTemplate.update("UPDATE sys_user SET remain_generate_count = ? WHERE id = ?", initialRemainCount, userId);
        }

        Map<String, Object> request = generateRequest();
        String response = mockMvc.perform(post("/api/ai/generate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.recordId").isNumber())
                .andExpect(jsonPath("$.data.content", containsString("开发环境 Mock 生成结果")))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode root = objectMapper.readTree(response);
        long recordId = root.get("data").get("recordId").asLong();

        String status = jdbcTemplate.queryForObject(
                "SELECT status FROM ai_generation_record WHERE id = ?",
                String.class,
                recordId
        );
        Integer remainCount = jdbcTemplate.queryForObject(
                "SELECT remain_generate_count FROM sys_user WHERE id = ?",
                Integer.class,
                userId
        );
        String outputContent = jdbcTemplate.queryForObject(
                "SELECT output_content FROM ai_generation_record WHERE id = ?",
                String.class,
                recordId
        );

        org.junit.jupiter.api.Assertions.assertEquals("SUCCESS", status);
        org.junit.jupiter.api.Assertions.assertEquals(initialRemainCount - 1, remainCount);
        org.junit.jupiter.api.Assertions.assertTrue(outputContent.contains("ARTICLE_REWRITE")
                || outputContent.contains("原文"));

        deleteUserData(username);
    }

    @Test
    void generateRejectsMissingTool() throws Exception {
        String username = uniqueUsername();
        deleteUserData(username);
        String token = registerAndGetToken(username);

        Map<String, Object> request = generateRequest();
        request.put("toolCode", "NOT_EXISTS");

        mockMvc.perform(post("/api/ai/generate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(20001))
                .andExpect(jsonPath("$.message").value("AI 工具不存在"));

        deleteUserData(username);
    }

    private Map<String, Object> generateRequest() {
        Map<String, Object> input = new LinkedHashMap<String, Object>();
        input.put("content", "这是一段需要改写的测试文章。");
        input.put("style", "公众号");
        input.put("wordCount", 800);

        Map<String, Object> request = new LinkedHashMap<String, Object>();
        request.put("toolCode", "ARTICLE_REWRITE");
        request.put("input", input);
        return request;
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
