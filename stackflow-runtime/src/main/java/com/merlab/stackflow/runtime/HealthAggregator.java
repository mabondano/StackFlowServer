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

import com.merlab.stackflow.domain.health.EngineHealth;
import com.merlab.stackflow.domain.health.HealthState;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Rules of the overall health (DISENO_CLASES_REST §5.5), pure Java (R2):
 * <ul>
 *   <li>{@code DOWN} only if the database is {@code DOWN}: without it there are no users and no jobs;</li>
 *   <li>{@code DEGRADED} if any other component is {@code DOWN} or {@code DEGRADED} (or the database is
 *       {@code DEGRADED});</li>
 *   <li>{@code NOT_INSTALLED} is not a failure and does not lower the state (§4.6);</li>
 *   <li>otherwise {@code UP}.</li>
 * </ul>
 */
public final class HealthAggregator {

    /** Name of the server-wide result. */
    public static final String SERVER = "stackflow";

    /** The one component whose failure brings the whole server down. */
    public static final String DATABASE = "database";

    private HealthAggregator() {
    }

    /** The server health from the health of each component, in the given order. */
    public static EngineHealth aggregate(List<EngineHealth> parts) {
        Map<String, HealthState> components = new LinkedHashMap<>();
        HealthState overall = HealthState.UP;
        for (EngineHealth part : parts) {
            components.put(part.engine(), part.state());
            overall = worse(overall, effect(part));
        }
        return new EngineHealth(SERVER, overall, components);
    }

    /** What a component does to the overall state. */
    private static HealthState effect(EngineHealth part) {
        return switch (part.state()) {
            case UP, NOT_INSTALLED -> HealthState.UP;
            case DEGRADED -> HealthState.DEGRADED;
            case DOWN -> DATABASE.equals(part.engine()) ? HealthState.DOWN : HealthState.DEGRADED;
        };
    }

    private static HealthState worse(HealthState a, HealthState b) {
        return rank(b) > rank(a) ? b : a;
    }

    private static int rank(HealthState state) {
        return switch (state) {
            case UP, NOT_INSTALLED -> 0;
            case DEGRADED -> 1;
            case DOWN -> 2;
        };
    }
}
