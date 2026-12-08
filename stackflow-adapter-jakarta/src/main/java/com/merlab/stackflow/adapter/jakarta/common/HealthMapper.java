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

import com.merlab.stackflow.contract.common.ComponentHealthDTO;
import com.merlab.stackflow.contract.common.HealthDTO;
import com.merlab.stackflow.contract.common.InfoDTO;
import com.merlab.stackflow.domain.health.EngineHealth;
import com.merlab.stackflow.domain.health.HealthState;
import com.merlab.stackflow.runtime.BuildInfo;
import com.merlab.stackflow.runtime.HealthAggregator;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Maps the health model to the contract DTOs of {@code /health} and {@code /info}. Pure Java (R8). */
public final class HealthMapper {

    private HealthMapper() {
    }

    /** Body of {@code /health/live}: the process answers, so it is {@code UP}, without components. */
    public static HealthDTO live() {
        return new HealthDTO(HealthState.UP.name(), List.of());
    }

    /** Body of {@code /health/ready}: overall state and one entry per component, in order. */
    public static HealthDTO toHealth(EngineHealth server) {
        List<ComponentHealthDTO> components = new ArrayList<>();
        server.components().forEach((name, state) -> components.add(new ComponentHealthDTO(name, state.name(), null)));
        return new HealthDTO(server.state().name(), components);
    }

    /** HTTP status of {@code /health/ready}: 503 only when the server is {@code DOWN}. */
    public static int readyStatus(EngineHealth server) {
        return server.state() == HealthState.DOWN ? 503 : 200;
    }

    /**
     * Body of {@code /info}: version, build time and the state of each engine (the components without the
     * database). The counters come with their engines (E3.4); until then {@code counts} is empty.
     */
    public static InfoDTO toInfo(BuildInfo build, EngineHealth server) {
        Map<String, String> engines = new LinkedHashMap<>();
        server.components().forEach((name, state) -> {
            if (!HealthAggregator.DATABASE.equals(name)) {
                engines.put(name, state.name());
            }
        });
        return new InfoDTO(build.version(), build.buildTime(), engines, Map.of());
    }
}
