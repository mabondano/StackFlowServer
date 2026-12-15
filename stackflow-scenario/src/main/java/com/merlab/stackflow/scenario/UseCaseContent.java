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

import java.util.List;
import java.util.Map;

/**
 * What a user sets in a use case (GSM8.2).
 *
 * @param description may be {@code null}
 */
public record UseCaseContent(String name, String description, List<Reference> references, List<Operation> operations) {

    public UseCaseContent {
        references = List.copyOf(references);
        operations = List.copyOf(operations);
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
     * An operation of its own. Nobody checks that it exists.
     *
     * @param params {@code null} without any
     */
    public record Operation(String name, Map<String, Object> params) {
    }
}
