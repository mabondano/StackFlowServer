/*
 * Copyright 2026 Merly Abondano
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.merlab.stackflow.host;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ComponentHealthDTO;
import com.merlab.stackflow.contract.common.HealthDTO;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Black-box test of {@code /health/live} and {@code /health/ready} (B5.1, R5) against the running server.
 *
 * <p>The bodies are read into the contract DTOs, failing on unknown fields: the server must answer exactly
 * the documented shape. Readiness depends on the installation, so it checks the rules, not one state.</p>
 */
class HealthIT extends AbstractStackflowIT {

    private static final String HEALTH = ApiPaths.API_BASE + ApiPaths.Health.RESOURCE;
    private static final String LIVE = HEALTH + ApiPaths.Health.LIVE;
    private static final String READY = HEALTH + ApiPaths.Health.READY;
    private static final String CORRELATION = "X-Correlation-Id";

    /** Default Jackson: an unknown field is an error, so extra fields in the response fail the test. */
    private static final ObjectMapper JSON = new ObjectMapper();

    private static final Set<String> OVERALL = Set.of("UP", "DEGRADED", "DOWN");
    private static final Set<String> COMPONENT = Set.of("UP", "DEGRADED", "DOWN", "NOT_INSTALLED");

    @Test
    void liveIsUpWithoutComponents() throws Exception {
        HttpResponse<String> response = getAnonymous(LIVE);

        assertEquals(200, response.statusCode(), "status of " + LIVE);
        assertTrue(response.headers().firstValue("Content-Type").orElse("").startsWith("application/json"),
                "JSON response");
        assertTrue(response.headers().firstValue(CORRELATION).isPresent(), "every response has a correlation id");
        assertEquals(new HealthDTO("UP", List.of()), JSON.readValue(response.body(), HealthDTO.class));
    }

    @Test
    void readyFollowsTheHealthRules() throws Exception {
        HttpResponse<String> response = getAnonymous(READY);
        HealthDTO health = JSON.readValue(response.body(), HealthDTO.class);

        assertTrue(OVERALL.contains(health.status()), "overall status " + health.status());
        assertEquals(health.status().equals("DOWN") ? 503 : 200, response.statusCode(),
                "503 only when DOWN; body: " + response.body());
        for (ComponentHealthDTO component : health.components()) {
            assertTrue(COMPONENT.contains(component.status()), "component " + component);
        }
        assertTrue(health.components().contains(new ComponentHealthDTO("merlabcore", "UP", null)), "MerLabCore works (E1.5)");
        boolean databaseDown = health.components().stream()
                .anyMatch(c -> c.name().equals("database") && c.status().equals("DOWN"));
        assertEquals(databaseDown, health.status().equals("DOWN"), "DOWN exactly when the database is DOWN");
    }

    @Test
    void healthEchoesTheCorrelationId() throws Exception {
        HttpResponse<String> response = getAnonymous(READY, CORRELATION, "it-health-b51");

        assertEquals("it-health-b51", response.headers().firstValue(CORRELATION).orElse(null));
    }
}
