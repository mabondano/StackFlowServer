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

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Something a scenario uses ({@code /scenarios/{id}/entities}; table {@code scenario_entities} of v1): a
 * signal, dataset, file, pipeline or model, with its role in the scenario.
 *
 * <p>Body of {@code POST /scenarios/{id}/entities} (without {@code id}) and items of the matching {@code GET}.
 * The server checks that the entity exists.</p>
 *
 * <p>Example: {@code {"id":21,"entityType":"PIPELINE","entityId":9,"role":"main"}}</p>
 *
 * @param id         link id; {@code null} in a request
 * @param entityType {@code SIGNAL}, {@code DATASET}, {@code FILE}, {@code PIPELINE} or {@code MODEL}
 * @param entityId   id of the entity
 * @param role       what it is for in the scenario, e.g. {@code main}, {@code input}, {@code reference};
 *                   optional, at most 100 characters
 */
public record ScenarioEntityDTO(
        @Positive Long id,
        @NotBlank @Pattern(regexp = ENTITY_TYPE_PATTERN) String entityType,
        @NotNull @Positive Long entityId,
        @Size(max = 100) String role) {

    /** The kinds of entity a scenario can use. */
    public static final String ENTITY_TYPE_PATTERN = "SIGNAL|DATASET|FILE|PIPELINE|MODEL";

    /** A request body. */
    public static ScenarioEntityDTO of(String entityType, long entityId, String role) {
        return new ScenarioEntityDTO(null, entityType, entityId, role);
    }
}
