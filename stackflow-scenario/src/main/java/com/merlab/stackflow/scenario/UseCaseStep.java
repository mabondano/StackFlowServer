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

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * One step of a use case (GSM10.2, DISENO_GSM §7).
 *
 * @param name            unique in the use case; later steps use the result under this name
 * @param id              the scenario or the project; {@code null} for the other kinds
 * @param pipelineVersion version of the project; {@code null} if its pipeline had no version yet
 * @param input           names of earlier steps, whose results go on the stack in this order
 * @param operation       as in a step of a pipeline; {@code null} for a scenario, a project and a comparison
 * @param params          options by name, in their order; empty if it has none
 */
public record UseCaseStep(String name, Kind kind, Long id, Integer pipelineVersion, List<String> input, String operation,
        Map<String, Object> params) {

    /** Option of {@link Kind#COMPARE}: how far two equal numbers may be apart. */
    public static final String TOLERANCE = "tolerance";

    /** What a step does. */
    public enum Kind {
        /** Runs a scenario with its own data and configuration. */
        SCENARIO,
        /** Runs the pipeline of a project on earlier results. */
        PROJECT,
        /** One step of a pipeline on earlier results. */
        RPN,
        /** One step of a pipeline on earlier results. */
        ALGORITHM,
        /** One step of a pipeline on earlier results. */
        SAVE,
        /** One step of a pipeline on earlier results. */
        MERLYNIX,
        /** Compares two earlier results. */
        COMPARE
    }

    public UseCaseStep {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(kind, "kind");
        input = input == null ? List.of() : List.copyOf(input);
        params = params == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(params));
    }

    UseCaseStep withVersion(Integer version) {
        return new UseCaseStep(name, kind, id, version, input, operation, params);
    }

    /** For the database; only what it has. */
    Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("name", name);
        map.put("kind", kind.name());
        put(map, "id", id);
        put(map, "pipelineVersion", pipelineVersion);
        put(map, "input", input.isEmpty() ? null : input);
        put(map, "operation", operation);
        put(map, "params", params.isEmpty() ? null : params);
        return map;
    }

    private static void put(Map<String, Object> map, String field, Object value) {
        if (value != null) {
            map.put(field, value);
        }
    }

    /** @param map written by {@link #toMap} */
    @SuppressWarnings("unchecked")
    static UseCaseStep of(Map<String, Object> map) {
        Number id = (Number) map.get("id");
        Number version = (Number) map.get("pipelineVersion");
        return new UseCaseStep((String) map.get("name"), Kind.valueOf((String) map.get("kind")),
                id == null ? null : id.longValue(), version == null ? null : version.intValue(),
                (List<String>) map.get("input"), (String) map.get("operation"), (Map<String, Object>) map.get("params"));
    }
}
