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
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

/**
 * A saved scenario ({@code /scenarios}, ScenarioManager; table {@code scenarios} of v1): a stack snapshot plus
 * parameters, with the data, pipelines or models it uses as {@link ScenarioEntityDTO entities}. Running it
 * ({@code POST /scenarios/{id}/runs}) starts an {@code ML_SCENARIO} job and records a {@link ScenarioRunDTO}.
 *
 * <p>A <b>golden</b> scenario has a reference run ({@code goldenRunId}): the regression job
 * ({@code POST /scenarios/golden/runs}, {@code SCENARIO_REGRESSION}) runs every golden scenario again and
 * compares the new run with that one. {@code PUT /scenarios/{id}/golden} sets it; {@code golden} and
 * {@code goldenRunId} are only in responses.</p>
 *
 * <p>Example: {@code {"id":5,"name":"EURUSD H1 clusters","projectId":4,"stackSnapshot":[{"type":"DATASET",
 * "ref":"dataset:3"}],"parameters":{"k":3},"golden":true,"goldenRunId":17,"createdAt":"2026-12-05T12:00:00Z"}}</p>
 *
 * @param id            scenario id; {@code null} in a request
 * @param name          name, at most 150 characters
 * @param description   free text; optional
 * @param projectId     project it belongs to; optional
 * @param stackSnapshot stack the run starts from, bottom first; at most {@value #MAX_SNAPSHOT_ELEMENTS} elements
 * @param parameters    named parameters of the run; optional
 * @param golden        whether it has a reference run; only in responses
 * @param goldenRunId   the reference run; only in responses, {@code null} when not golden
 * @param createdAt     when it was saved (ISO-8601); only in responses
 */
public record ScenarioDTO(
        @Positive Long id,
        @NotBlank @Size(max = 150) String name,
        @Size(max = 4_000) String description,
        @Positive Long projectId,
        @NotNull @Size(max = MAX_SNAPSHOT_ELEMENTS) List<@NotNull @Valid StackElementDTO> stackSnapshot,
        Map<String, Object> parameters,
        Boolean golden,
        @Positive Long goldenRunId,
        String createdAt) {

    /** Most elements a snapshot may hold (the default stack depth). */
    public static final int MAX_SNAPSHOT_ELEMENTS = 256;

    /** A request body with only the fields a client sets. */
    public static ScenarioDTO request(String name, Long projectId, List<StackElementDTO> stackSnapshot,
            Map<String, Object> parameters) {
        return new ScenarioDTO(null, name, null, projectId, stackSnapshot, parameters, null, null, null);
    }
}
