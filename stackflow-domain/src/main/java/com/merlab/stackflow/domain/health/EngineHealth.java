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

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Health of one engine or backend (DISENO_CLASES_REST §5.5): its overall state and, if it has parts,
 * the state of each part (for example the vector store of PegasusRAG).
 *
 * @param engine     name, for example {@code database}, {@code merlabcore}, {@code pegasus}
 * @param state      overall state
 * @param components state of each part, in a stable order; empty if it has no parts
 */
public record EngineHealth(String engine, HealthState state, Map<String, HealthState> components) {

    public EngineHealth {
        Objects.requireNonNull(engine, "engine");
        Objects.requireNonNull(state, "state");
        components = components == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(components));
    }

    /** Health without parts. */
    public static EngineHealth of(String engine, HealthState state) {
        return new EngineHealth(engine, state, Map.of());
    }
}
