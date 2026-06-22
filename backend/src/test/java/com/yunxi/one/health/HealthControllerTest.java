package com.yunxi.one.health;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class HealthControllerTest {

    private final HealthController controller = new HealthController();

    @ParameterizedTest
    @ValueSource(strings = {"/api", "/api/", "/api/health"})
    void apiEntryPointsUseTheSameHealthyPayload(String ignoredPath) {
        assertThat(controller.health().getData())
                .containsEntry("status", "UP")
                .containsEntry("service", "yunxi-one-backend");
    }
}
