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
package com.merlab.stackflow.contract.usecase;

import com.merlab.stackflow.contract.scenario.ScenarioDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

/**
 * A use case of MerLabCore ({@code /usecases}, DA-015, DISENO_GSM §7): an application that solves a problem with projects,
 * scenarios and operations of its own. {@code steps} says what runs, one after the other (DA-016), with
 * {@code POST /usecases/{id}/runs}; without steps it is a
 * draft. {@code references} and {@code operations} are notes: they never run.
 *
 * <p>Not to be confused with {@code rag.UseCaseDTO}, the use cases of PegasusRAG ({@code /rag/usecases}).</p>
 *
 * <p>Example: {@code {"id":2,"name":"EURUSD analysis","references":[{"type":"PROJECT","id":4,"role":"indicators",
 * "available":true},{"type":"SCENARIO","id":6,"role":"calm market","available":true}],
 * "operations":[{"name":"Compare results","params":{"tolerance":0.001}}],"config":{},
 * "steps":[{"name":"calm","kind":"SCENARIO","id":6}],"output":"calm","status":"READY","missing":[],"createdBy":1,
 * "createdAt":"2026-12-15T12:00:00Z","updatedAt":"2026-12-15T12:00:00Z"}}</p>
 *
 * @param id          use case id; only in responses
 * @param name        name, at most 150 characters
 * @param description the problem it solves; optional
 * @param references  the projects and scenarios it uses; optional
 * @param operations  operations of its own, stored as they are; optional
 * @param config      named values for the steps that are no scenario: numbers, texts, true/false or lists; optional
 * @param steps       what runs, in this order; optional
 * @param output      name of the step whose result is the result of the use case; without it, the last one
 * @param status      {@code DRAFT} or {@code READY}, calculated by the server; only in responses
 * @param missing     what is missing to be ready, such as {@code steps}, {@code config.window}, {@code steps[0].id} or
 *                    {@code steps[0].scenario.projectId}; only in responses
 * @param createdBy   who created it; only in responses
 * @param createdAt   when it was created (ISO-8601); only in responses
 * @param updatedAt   when it was last changed (ISO-8601); only in responses
 */
public record MerLabUseCaseDTO(
        @Positive Long id,
        @NotBlank @Size(max = 150) String name,
        @Size(max = 4_000) String description,
        @Size(max = MAX_PARTS) List<@NotNull @Valid UseCaseReferenceDTO> references,
        @Size(max = MAX_PARTS) List<@NotNull @Valid UseCaseOperationDTO> operations,
        Map<@Pattern(regexp = ScenarioDTO.CONFIG_NAME_PATTERN) String, @NotNull Object> config,
        @Size(max = MAX_PARTS) List<@NotNull @Valid UseCaseStepDTO> steps,
        @Size(min = 1, max = 100) String output,
        @Pattern(regexp = "DRAFT|READY") String status,
        List<String> missing,
        @Positive Long createdBy,
        String createdAt,
        String updatedAt) {

    /** Most references, operations and steps of one use case. */
    public static final int MAX_PARTS = 200;

    /** A request body for a draft: what a client sets, without anything to run. */
    public static MerLabUseCaseDTO request(String name, String description, List<UseCaseReferenceDTO> references,
            List<UseCaseOperationDTO> operations) {
        return new MerLabUseCaseDTO(null, name, description, references, operations, null, null, null, null, null, null,
                null, null);
    }
}
