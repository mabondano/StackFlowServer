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
import static org.junit.jupiter.api.Assertions.assertNull;

import com.merlab.stackflow.contract.common.ComponentHealthDTO;
import com.merlab.stackflow.contract.common.HealthDTO;
import com.merlab.stackflow.contract.common.InfoDTO;
import com.merlab.stackflow.domain.health.EngineHealth;
import com.merlab.stackflow.domain.health.HealthState;
import com.merlab.stackflow.runtime.BuildInfo;
import com.merlab.stackflow.runtime.HealthAggregator;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class HealthMapperTest {

    private static final EngineHealth SERVER = HealthAggregator.aggregate(List.of(
            EngineHealth.of("database", HealthState.UP),
            EngineHealth.of("merlabcore", HealthState.DOWN),
            EngineHealth.of("pegasus", HealthState.NOT_INSTALLED)));

    @Test
    void liveIsUpWithoutComponents() {
        assertEquals(new HealthDTO("UP", List.of()), HealthMapper.live());
    }

    @Test
    void readyListsEveryComponentInOrder() {
        HealthDTO dto = HealthMapper.toHealth(SERVER);
        assertEquals("DEGRADED", dto.status());
        assertEquals(List.of(new ComponentHealthDTO("database", "UP", null),
                new ComponentHealthDTO("merlabcore", "DOWN", null),
                new ComponentHealthDTO("pegasus", "NOT_INSTALLED", null)), dto.components());
    }

    @Test
    void readyIs503OnlyWhenDown() {
        assertEquals(200, HealthMapper.readyStatus(SERVER));
        assertEquals(200, HealthMapper.readyStatus(EngineHealth.of("stackflow", HealthState.UP)));
        assertEquals(503, HealthMapper.readyStatus(EngineHealth.of("stackflow", HealthState.DOWN)));
    }

    @Test
    void infoShowsTheEnginesWithoutTheDatabase() {
        InfoDTO dto = HealthMapper.toInfo(new BuildInfo("2.0.0-SNAPSHOT", "2026-12-08T10:15:00Z"), SERVER,
                Map.of("algorithms", 442L));
        assertEquals("2.0.0-SNAPSHOT", dto.version());
        assertEquals("2026-12-08T10:15:00Z", dto.buildTime());
        assertEquals(List.of("merlabcore", "pegasus"), List.copyOf(dto.engines().keySet()));
        assertEquals("NOT_INSTALLED", dto.engines().get("pegasus"));
        assertEquals(Map.of("algorithms", 442L), dto.counts());
    }

    @Test
    void infoWithoutBuildTime() {
        assertNull(HealthMapper.toInfo(new BuildInfo("2.0.0", null), SERVER, Map.of()).buildTime());
    }
}
