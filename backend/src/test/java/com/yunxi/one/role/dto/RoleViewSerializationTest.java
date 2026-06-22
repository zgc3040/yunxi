package com.yunxi.one.role.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunxi.one.role.domain.AiRole;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class RoleViewSerializationTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void userRoleViewsExposePublicKeyInsteadOfDatabaseId() {
        AiRole role = new AiRole(6L, "测试角色", OffsetDateTime.now());
        role.setPublicId("01f56777-b838-4a62-b5aa-a10b78070af1");
        role.setCharacterConfig("{\"personality\":\"温柔\",\"speaking_style\":\"自然\"}");

        JsonNode summary = objectMapper.valueToTree(RoleSummaryView.from(role));
        JsonNode detail = objectMapper.valueToTree(RoleDetailView.from(role));

        assertThat(summary.has("id")).isFalse();
        assertThat(detail.has("id")).isFalse();
        assertThat(summary.path("roleKey").asText()).isEqualTo(role.getPublicId());
        assertThat(detail.has("roleKey")).isFalse();
        assertThat(summary.has("characterConfig")).isFalse();
        assertThat(summary.has("roleSource")).isFalse();
        assertThat(summary.has("visibility")).isFalse();
        assertThat(summary.has("reviewStatus")).isFalse();
        assertThat(detail.has("characterConfig")).isFalse();
        assertThat(detail.has("modelName")).isFalse();
        assertThat(detail.has("promptVersion")).isFalse();
        assertThat(detail.path("personality").asText()).isEqualTo("温柔");
        assertThat(detail.path("speakingStyle").asText()).isEqualTo("自然");
    }
}
