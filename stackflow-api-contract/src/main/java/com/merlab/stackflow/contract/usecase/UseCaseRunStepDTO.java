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

import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.stack.StackElementDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.util.List;
import java.util.Map;

/**
 * One step of a run, an item of {@link UseCaseRunDTO#steps()}. Response only.
 *
 * <p>Example: {@code {"step":{"name":"same","kind":"COMPARE","input":["fast","slow"]},"status":"COMPLETED",
 * "comparison":{"equal":true,"differenceCount":0,"differences":[],"tolerance":1.0E-9},
 * "startedAt":"2026-12-15T12:00:00Z","finishedAt":"2026-12-15T12:00:01Z"}}</p>
 *
 * @param step          copy of the step
 * @param status        {@code PENDING}, {@code RUNNING}, {@code COMPLETED}, {@code FAILED}, {@code CANCELLED}, or
 *                      {@code SKIPPED} if the run ended before its turn
 * @param scenarioRunId the run in {@code /scenarios/{id}/runs}; only of a step {@code SCENARIO}
 * @param outputs       its final stack, bottom first; only in {@code GET /usecases/{id}/runs/{runId}}, not in the list
 * @param metrics       named numbers given by the algorithms
 * @param saved         what it has stored, such as {@code signal:40}
 * @param comparison    only of a step {@code COMPARE}; differences are no failure
 * @param error         why it failed; only when {@code FAILED}
 * @param startedAt     when it started (ISO-8601); {@code null} until then
 * @param finishedAt    when it ended (ISO-8601); {@code null} until then
 */
public record UseCaseRunStepDTO(
        @NotNull @Valid UseCaseStepDTO step,
        @NotBlank @Pattern(regexp = "PENDING|RUNNING|COMPLETED|FAILED|CANCELLED|SKIPPED") String status,
        @Positive Long scenarioRunId,
        List<@NotNull @Valid StackElementDTO> outputs,
        Map<String, Double> metrics,
        List<String> saved,
        @Valid UseCaseComparisonDTO comparison,
        @Valid ErrorDTO error,
        String startedAt,
        String finishedAt) {
}
