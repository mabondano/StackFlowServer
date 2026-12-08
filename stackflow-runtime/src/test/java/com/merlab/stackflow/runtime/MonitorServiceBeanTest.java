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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.domain.health.EngineHealth;
import com.merlab.stackflow.domain.health.HealthState;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.junit.jupiter.api.Test;

/** {@link MonitorServiceBean} with simulated readiness checks (the real one is tested in the host). */
class MonitorServiceBeanTest {

    private static HealthCheck check(String name, HealthCheckResponse.Status status) {
        return () -> new HealthCheckResponse(name, status, Optional.of(Map.of("<default>", status.name())));
    }

    private static final HealthCheck OTHER_UP = check("Some other check", HealthCheckResponse.Status.UP);

    @Test
    void withoutTheDataSourceCheckTheServerIsUpWithoutComponents() {
        EngineHealth health = new MonitorServiceBean(List.of(OTHER_UP)).health();
        assertEquals("stackflow", health.engine());
        assertEquals(HealthState.UP, health.state());
        assertTrue(health.components().isEmpty());
    }

    @Test
    void databaseUpIsAComponent() {
        EngineHealth health = new MonitorServiceBean(List.of(OTHER_UP,
                check(DatabaseHealth.DATASOURCE_CHECK, HealthCheckResponse.Status.UP))).health();
        assertEquals(HealthState.UP, health.state());
        assertEquals(Map.of("database", HealthState.UP), health.components());
    }

    @Test
    void databaseDownBringsTheServerDown() {
        EngineHealth health = new MonitorServiceBean(List.of(
                check(DatabaseHealth.DATASOURCE_CHECK, HealthCheckResponse.Status.DOWN))).health();
        assertEquals(HealthState.DOWN, health.state());
        assertEquals(Map.of("database", HealthState.DOWN), health.components());
    }

    @Test
    void aFailingOtherCheckIsSkipped() {
        HealthCheck broken = () -> {
            throw new IllegalStateException("broken check");
        };
        EngineHealth health = new MonitorServiceBean(List.of(broken,
                check(DatabaseHealth.DATASOURCE_CHECK, HealthCheckResponse.Status.UP))).health();
        assertEquals(Map.of("database", HealthState.UP), health.components());
    }
}
