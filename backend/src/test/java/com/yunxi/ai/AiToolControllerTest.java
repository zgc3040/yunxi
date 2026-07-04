package com.yunxi.ai;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("dev")
@AutoConfigureMockMvc
@SpringBootTest
class AiToolControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void homeToolsArePublicAndReturnCoreTools() throws Exception {
        mockMvc.perform(get("/api/ai/tools"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.length()", greaterThanOrEqualTo(4)))
                .andExpect(jsonPath("$.data[*].code", hasItem("ARTICLE_REWRITE")))
                .andExpect(jsonPath("$.data[*].code", hasItem("LINK_REWRITE")))
                .andExpect(jsonPath("$.data[*].code", hasItem("COPY_REWRITE")))
                .andExpect(jsonPath("$.data[*].code", hasItem("MULTI_ARTICLE_FUSION")));
    }

    @Test
    void toolDetailReturnsInputSchema() throws Exception {
        mockMvc.perform(get("/api/ai/tools/ARTICLE_REWRITE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.code").value("ARTICLE_REWRITE"))
                .andExpect(jsonPath("$.data.inputSchema[0].field").value("content"));
    }

    @Test
    void templateGroupsArePublicAndGroupedByCategory() throws Exception {
        mockMvc.perform(get("/api/templates/groups"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data[*].categoryCode", hasItem("NEW_MEDIA")))
                .andExpect(jsonPath("$.data[*].categoryCode", hasItem("SHORT_VIDEO")))
                .andExpect(jsonPath("$.data[0].tools.length()", greaterThanOrEqualTo(1)));
    }

    @Test
    void templateGroupsSupportKeywordFilter() throws Exception {
        mockMvc.perform(get("/api/templates/groups").param("keyword", "小红书"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data[*].categoryCode", hasItem("NEW_MEDIA")))
                .andExpect(jsonPath("$.data[0].tools[*].code", hasItem("XIAOHONGSHU_CREATE")))
                .andExpect(jsonPath("$.data[0].tools[*].code", not(hasItem("AD_CREATIVE"))));
    }

    @Test
    void missingToolReturnsBusinessError() throws Exception {
        mockMvc.perform(get("/api/ai/tools/NOT_EXISTS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(20001))
                .andExpect(jsonPath("$.message").value("AI 工具不存在"));
    }
}
