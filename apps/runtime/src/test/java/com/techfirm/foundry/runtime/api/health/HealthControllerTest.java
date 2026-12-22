package com.techfirm.foundry.runtime.api.health;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class HealthControllerTest {

    private final HealthController controller = new HealthController();

    @Test
    void shouldReportRuntimeAsHealthy() {
        HealthController.HealthResponse response = controller.health();

        assertEquals("UP", response.status());
        assertEquals("foundry-runtime", response.service());
    }
}