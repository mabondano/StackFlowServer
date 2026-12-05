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
package com.merlab.stackflow.contract.common;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class HealthDTOTest {

    /** Readiness without PegasusRAG installed: overall UP (DISENO_CLASES_REST §4.6). */
    private static HealthDTO readyWithoutPegasus() {
        return new HealthDTO("UP", List.of(
                new ComponentHealthDTO("database", "UP", null),
                new ComponentHealthDTO("merlabcore", "UP", null),
                new ComponentHealthDTO("pegasus", "NOT_INSTALLED", "merlab-rag is not part of this build")));
    }

    @Test
    void roundTripKeepsAllFields() {
        HealthDTO health = readyWithoutPegasus();
        assertEquals(health, roundTrip(health, HealthDTO.class));
    }

    @Test
    void readsTheDocumentedJsonShape() {
        String json = "{\"status\":\"DEGRADED\",\"components\":["
                + "{\"name\":\"database\",\"status\":\"UP\"},"
                + "{\"name\":\"pegasus\",\"status\":\"DOWN\",\"detail\":\"Ollama not reachable\"}]}";
        assertEquals(new HealthDTO("DEGRADED", List.of(
                        new ComponentHealthDTO("database", "UP", null),
                        new ComponentHealthDTO("pegasus", "DOWN", "Ollama not reachable"))),
                fromJson(json, HealthDTO.class));
    }

    @Test
    void readinessWithAnUninstalledEngineIsValid() {
        assertValid(readyWithoutPegasus());
    }

    @Test
    void livenessWithoutComponentsIsValid() {
        assertValid(new HealthDTO("UP", List.of()));
    }

    @Test
    void notInstalledIsOnlyAComponentStatus() {
        assertEquals(Set.of("status"), violatedFields(new HealthDTO("NOT_INSTALLED", List.of())));
    }

    @Test
    void unknownStatusesAreRejected() {
        assertEquals(Set.of("status"), violatedFields(new HealthDTO("OK", List.of())));
        assertEquals(Set.of("components[0].status"),
                violatedFields(new HealthDTO("UP", List.of(new ComponentHealthDTO("database", "up", null)))));
    }

    @Test
    void componentNeedsAName() {
        assertEquals(Set.of("components[0].name"),
                violatedFields(new HealthDTO("UP", List.of(new ComponentHealthDTO(" ", "UP", null)))));
    }
}
