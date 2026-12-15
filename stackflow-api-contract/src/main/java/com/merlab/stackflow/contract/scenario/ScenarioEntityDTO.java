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
package com.merlab.stackflow.contract.scenario;

import com.merlab.stackflow.contract.stack.StackElementDTO;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Stored data that a scenario uses (DISENO_GSM §4, table {@code scenario_entities}): an item of
 * {@link ScenarioDTO#data()} and of {@code GET /scenarios/{id}/entities}, and the body of
 * {@code POST /scenarios/{id}/entities}. It points to the data; it never copies it.
 *
 * <p>The program is not here: it is the project of the scenario. {@code model:} is for trained models (group H).</p>
 *
 * <p>Example: {@code {"id":21,"ref":"signal:12","role":"input","available":true}}</p>
 *
 * @param id        id inside the scenario, to take it off the list; only in responses
 * @param ref       {@code signal:12}, {@code dataset:3}, {@code file:7} or {@code model:5}
 * @param role      what it is for, such as {@code input}; optional, at most 100 characters
 * @param available {@code false} if the data was deleted or its owner no longer lends it; only in responses
 */
public record ScenarioEntityDTO(
        @Positive Long id,
        @NotBlank @Pattern(regexp = StackElementDTO.REF_PATTERN) String ref,
        @Size(max = 100) String role,
        Boolean available) {

    /** A request item. */
    public static ScenarioEntityDTO of(String ref, String role) {
        return new ScenarioEntityDTO(null, ref, role, null);
    }
}
