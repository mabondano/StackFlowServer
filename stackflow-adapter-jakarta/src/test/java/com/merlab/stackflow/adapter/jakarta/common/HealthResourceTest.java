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
package com.merlab.stackflow.adapter.jakarta.common;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.contract.common.HealthDTO;
import com.merlab.stackflow.domain.health.EngineHealth;
import com.merlab.stackflow.domain.health.HealthState;
import com.merlab.stackflow.domain.monitor.Component;
import com.merlab.stackflow.runtime.HealthAggregator;
import com.merlab.stackflow.runtime.MonitorService;
import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The {@code 503} path of readiness, which a running test server with no database check cannot show yet. */
class HealthResourceTest {

    private static Response readyWith(HealthState database) {
        EngineHealth server = HealthAggregator.aggregate(List.of(EngineHealth.of("database", database)));
        return new HealthResource(new MonitorService() {
            @Override
            public EngineHealth health() {
                return server;
            }

            @Override
            public List<Component> components() {
                throw new UnsupportedOperationException();
            }

            @Override
            public Map<String, Double> metrics() {
                throw new UnsupportedOperationException();
            }
        }).ready();
    }

    @Test
    void databaseDownGives503Down() {
        Response response = readyWith(HealthState.DOWN);
        assertEquals(503, response.getStatus());
        assertEquals("DOWN", ((HealthDTO) response.getEntity()).status());
    }

    @Test
    void databaseUpGives200Up() {
        Response response = readyWith(HealthState.UP);
        assertEquals(200, response.getStatus());
        assertEquals("UP", ((HealthDTO) response.getEntity()).status());
    }
}
