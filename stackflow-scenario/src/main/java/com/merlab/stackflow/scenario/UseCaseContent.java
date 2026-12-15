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

/**
 * What a user sets in a use case (GSM8.2, steps GSM10.2).
 *
 * @param description may be {@code null}
 * @param config      named values for the steps; a scenario has its own
 * @param steps       what runs, one after the other; none in a draft
 * @param output      name of the step that gives the result; {@code null} for the last one
 */
public record UseCaseContent(String name, String description, List<Reference> references, List<Operation> operations,
        Map<String, Object> config, List<UseCaseStep> steps, String output) {

    public UseCaseContent {
        references = List.copyOf(references);
        operations = List.copyOf(operations);
        config = Collections.unmodifiableMap(new LinkedHashMap<>(config));
        steps = List.copyOf(steps);
    }

    /**
     * A project or a scenario that it uses.
     *
     * @param type {@code PROJECT} or {@code SCENARIO}
     * @param role what it is for; may be {@code null}
     */
    public record Reference(String type, long id, String role) {
    }

    /**
     * An idea of the user, such as a note. It never runs; what runs is in {@link #steps}.
     *
     * @param params {@code null} without any
     */
    public record Operation(String name, Map<String, Object> params) {
    }
}
