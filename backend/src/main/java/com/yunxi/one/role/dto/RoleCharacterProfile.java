package com.yunxi.one.role.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

final class RoleCharacterProfile {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private RoleCharacterProfile() {
    }

    static Values from(String characterConfig) {
        if (characterConfig == null || characterConfig.isBlank()) {
            return Values.EMPTY;
        }
        try {
            JsonNode node = OBJECT_MAPPER.readTree(characterConfig);
            return new Values(
                    text(node, "personality"),
                    firstText(node, "background", "backstory"),
                    text(node, "relationship"),
                    firstText(node, "speakingStyle", "speaking_style"),
                    text(node, "boundaries"),
                    node.path("activeMessageEnabled").asBoolean(false));
        } catch (Exception ignored) {
            return Values.EMPTY;
        }
    }

    private static String firstText(JsonNode node, String... fields) {
        for (String field : fields) {
            String value = text(node, field);
            if (value != null) return value;
        }
        return null;
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isTextual() && !value.asText().isBlank() ? value.asText() : null;
    }

    record Values(String personality, String background, String relationship, String speakingStyle,
                  String boundaries, boolean activeMessageEnabled) {
        private static final Values EMPTY = new Values(null, null, null, null, null, false);
    }
}
