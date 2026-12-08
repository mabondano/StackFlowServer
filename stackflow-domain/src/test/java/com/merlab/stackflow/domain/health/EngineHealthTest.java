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
package com.merlab.stackflow.domain.health;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class EngineHealthTest {

    @Test
    void withoutPartsHasEmptyComponents() {
        EngineHealth health = EngineHealth.of("merlabcore", HealthState.UP);
        assertTrue(health.components().isEmpty());
        assertTrue(new EngineHealth("x", HealthState.UP, null).components().isEmpty());
    }

    @Test
    void componentsKeepOrderAndCannotBeChanged() {
        Map<String, HealthState> parts = new LinkedHashMap<>();
        parts.put("vectorStore", HealthState.UP);
        parts.put("ollama", HealthState.DOWN);
        EngineHealth health = new EngineHealth("pegasus", HealthState.DEGRADED, parts);
        parts.put("later", HealthState.UP);

        assertEquals(List.of("vectorStore", "ollama"), List.copyOf(health.components().keySet()));
        assertThrows(UnsupportedOperationException.class, () -> health.components().put("x", HealthState.UP));
    }

    @Test
    void engineAndStateAreRequired() {
        assertThrows(NullPointerException.class, () -> EngineHealth.of(null, HealthState.UP));
        assertThrows(NullPointerException.class, () -> EngineHealth.of("x", null));
    }
}
