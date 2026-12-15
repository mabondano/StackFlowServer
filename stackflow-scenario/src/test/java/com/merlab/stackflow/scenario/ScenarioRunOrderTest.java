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
package com.merlab.stackflow.scenario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.merlab.stackflow.domain.error.ValidationFailedException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** {@link ScenarioRunOrder} (GSM6.1): {@code /jobs} and {@code /schedules} accept any payload. */
class ScenarioRunOrderTest {

    @Test
    void itGoesAndComesBack() {
        ScenarioRunOrder order = ScenarioRunOrder.of(Map.of("scenarioIds", List.of(5, 6L, 5), "revision", "LATEST"));
        assertEquals(new ScenarioRunOrder(List.of(5L, 6L), Revision.LATEST), order);
        assertEquals(order, ScenarioRunOrder.of(order.toPayload()));
        assertEquals(Revision.FIXED, ScenarioRunOrder.of(Map.of("scenarioIds", List.of(5))).revision());
    }

    @Test
    void aWrongPayloadIsRefused() {
        refused("scenarioIds", Map.of());
        refused("scenarioIds", Map.of("scenarioIds", 5));
        refused("scenarioIds", Map.of("scenarioIds", List.of()));
        refused("scenarioIds", Map.of("scenarioIds", Collections.nCopies(501, 5)));
        refused("scenarioIds", Map.of("scenarioIds", List.of(1.5)));
        refused("scenarioIds", Map.of("scenarioIds", List.of(0)));
        refused("revision", Map.of("scenarioIds", List.of(5), "revision", "OLD"));
        refused("admin", Map.of("scenarioIds", List.of(5), "admin", true));
    }

    private static void refused(String field, Map<String, Object> payload) {
        ValidationFailedException e = assertThrows(ValidationFailedException.class, () -> ScenarioRunOrder.of(payload));
        assertEquals(field, e.details().get(0).field());
    }
}
