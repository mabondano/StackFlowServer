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
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

/**
 * A scenario ({@code /scenarios}, DA-015, DISENO_GSM §4): a situation that can be repeated, with its data, its
 * configuration and, if wanted, the project that runs. Only the name is needed; the rest can come later.
 *
 * <p>It points to its data and to one fixed version of the pipeline of the project. {@code POST /scenarios/{id}/runs}
 * runs it as an {@code ML_SCENARIO} job and records a {@link ScenarioRunDTO}.</p>
 *
 * <p>A <b>golden</b> scenario has a reference run: the regression job ({@code POST /scenarios/golden/runs}) runs it
 * again and compares. {@code PUT /scenarios/{id}/golden} sets it.</p>
 *
 * <p>Example: {@code {"id":5,"name":"Noisy voice","projectId":4,"pipelineVersion":3,"data":[{"id":21,
 * "ref":"signal:12","role":"input","available":true}],"config":{"cutoff":0.2},"status":"READY","missing":[],
 * "golden":true,"goldenRunId":17,"createdBy":1,"createdAt":"2026-12-15T12:00:00Z",
 * "updatedAt":"2026-12-15T12:00:00Z"}}</p>
 *
 * @param id              scenario id; only in responses
 * @param name            name, at most 150 characters
 * @param description     free text; optional
 * @param projectId       the program that runs; optional
 * @param pipelineVersion fixed version of its pipeline; with a project and without it, the version in use now
 * @param data            stored data for the stack, in order; the last one is on top; optional
 * @param config          named values that the program uses: numbers, texts, true/false or lists; optional
 * @param stackSnapshot   values written here, below {@code data}; references go into {@code data}; optional
 * @param status          {@code DRAFT} or {@code READY}, calculated by the server; only in responses
 * @param missing         what is missing to be ready, such as {@code projectId} or {@code signal:12}; only in responses
 * @param golden          whether it has a reference run; only in responses
 * @param goldenRunId     the reference run; only in responses, {@code null} when not golden
 * @param createdBy       who created it; only in responses, {@code null} if that user was deleted
 * @param createdAt       when it was created (ISO-8601); only in responses
 * @param updatedAt       when it was last changed (ISO-8601); only in responses
 */
public record ScenarioDTO(
        @Positive Long id,
        @NotBlank @Size(max = 150) String name,
        @Size(max = 4_000) String description,
        @Positive Long projectId,
        @Min(1) Integer pipelineVersion,
        @Size(max = MAX_DATA) List<@NotNull @Valid ScenarioEntityDTO> data,
        Map<@Pattern(regexp = CONFIG_NAME_PATTERN) String, @NotNull Object> config,
        @Size(max = MAX_SNAPSHOT_ELEMENTS) List<@NotNull @Valid StackElementDTO> stackSnapshot,
        @Pattern(regexp = "DRAFT|READY") String status,
        List<String> missing,
        Boolean golden,
        @Positive Long goldenRunId,
        @Positive Long createdBy,
        String createdAt,
        String updatedAt) {

    /** Most stored data one scenario may use (the default stack depth). */
    public static final int MAX_DATA = 256;

    /** Most values a snapshot may hold (the default stack depth). */
    public static final int MAX_SNAPSHOT_ELEMENTS = 256;

    /**
     * Name of a value of the configuration. {@code stack} is taken: {@code "$stack"} is the top of the stack. The server
     * also refuses the names of operations, such as {@code mean}.
     */
    public static final String CONFIG_NAME_PATTERN = "(?!stack$)[A-Za-z][A-Za-z0-9_]{0,99}";

    /** A request body with only the fields a client sets, except {@code description} and {@code stackSnapshot}. */
    public static ScenarioDTO request(String name, Long projectId, Integer pipelineVersion,
            List<ScenarioEntityDTO> data, Map<String, Object> config) {
        return new ScenarioDTO(null, name, null, projectId, pipelineVersion, data, config, null, null, null, null, null,
                null, null, null);
    }
}
