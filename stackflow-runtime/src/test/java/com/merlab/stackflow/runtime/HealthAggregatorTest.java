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
package com.merlab.stackflow.runtime;

import static com.merlab.stackflow.domain.health.HealthState.DEGRADED;
import static com.merlab.stackflow.domain.health.HealthState.DOWN;
import static com.merlab.stackflow.domain.health.HealthState.NOT_INSTALLED;
import static com.merlab.stackflow.domain.health.HealthState.UP;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.domain.health.EngineHealth;
import com.merlab.stackflow.domain.health.HealthState;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class HealthAggregatorTest {

    private static HealthState overall(EngineHealth... parts) {
        return HealthAggregator.aggregate(List.of(parts)).state();
    }

    @Test
    void noComponentsIsUp() {
        EngineHealth health = HealthAggregator.aggregate(List.of());
        assertEquals(HealthAggregator.SERVER, health.engine());
        assertEquals(UP, health.state());
        assertEquals(Map.of(), health.components());
    }

    @Test
    void allUpIsUp() {
        assertEquals(UP, overall(EngineHealth.of("database", UP), EngineHealth.of("merlabcore", UP)));
    }

    @Test
    void databaseDownIsDown() {
        assertEquals(DOWN, overall(EngineHealth.of("database", DOWN), EngineHealth.of("merlabcore", UP)));
        assertEquals(DOWN, overall(EngineHealth.of("pegasus", DOWN), EngineHealth.of("database", DOWN)));
    }

    @Test
    void engineDownOrDegradedIsDegraded() {
        assertEquals(DEGRADED, overall(EngineHealth.of("database", UP), EngineHealth.of("merlabcore", DOWN)));
        assertEquals(DEGRADED, overall(EngineHealth.of("database", UP), EngineHealth.of("pegasus", DEGRADED)));
        assertEquals(DEGRADED, overall(EngineHealth.of("database", DEGRADED)));
    }

    @Test
    void notInstalledIsNoFailure() {
        assertEquals(UP, overall(EngineHealth.of("database", UP), EngineHealth.of("pegasus", NOT_INSTALLED),
                EngineHealth.of("modelforge", NOT_INSTALLED)));
    }

    @Test
    void componentsAreListedInOrder() {
        EngineHealth health = HealthAggregator.aggregate(List.of(EngineHealth.of("database", UP),
                EngineHealth.of("merlabcore", DEGRADED), EngineHealth.of("pegasus", NOT_INSTALLED)));
        assertEquals(List.of("database", "merlabcore", "pegasus"), List.copyOf(health.components().keySet()));
        assertEquals(NOT_INSTALLED, health.components().get("pegasus"));
        assertEquals(DEGRADED, health.state());
    }
}
