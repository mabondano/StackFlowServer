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

import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.job.JobStatuses;
import com.merlab.stackflow.contract.stack.StackElementDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.util.List;
import java.util.Map;

/**
 * One run of a scenario ({@code GET /scenarios/{id}/runs}; table {@code scenario_runs} of v1). Response only.
 *
 * <p>Each run is an {@code ML_SCENARIO} job (or part of a {@code SCENARIO_REGRESSION} job); {@code status} is
 * that job's state. When it ends, {@code outputs} holds the final stack and {@code metrics} the numbers the
 * run reported; two runs are compared on these ({@code /runs/{a}/compare/{b}}). A failed run has
 * {@code error} instead.</p>
 *
 * <p>Example: {@code {"id":17,"scenarioId":5,"jobId":"42","status":"COMPLETED","userId":1,
 * "outputs":[{"type":"VECTOR","value":[0.12,0.55,0.33]}],"metrics":{"inertia":12.4},
 * "startedAt":"2026-12-05T12:00:00Z","finishedAt":"2026-12-05T12:00:03Z"}}</p>
 *
 * @param id         run id
 * @param scenarioId scenario that ran
 * @param jobId      job that ran it, see {@code /jobs/{jobId}}
 * @param status     state of that job, see {@link JobStatuses}
 * @param userId     who started it; {@code null} for scheduled runs
 * @param outputs    final stack, bottom first; {@code null} until it completes
 * @param metrics    named numbers reported by the run; optional
 * @param error      why it failed; only when {@code FAILED}
 * @param startedAt  when it started (ISO-8601)
 * @param finishedAt when it ended (ISO-8601); {@code null} until then
 */
public record ScenarioRunDTO(
        @NotNull @Positive Long id,
        @NotNull @Positive Long scenarioId,
        @NotBlank String jobId,
        @NotBlank @Pattern(regexp = JobStatuses.PATTERN) String status,
        @Positive Long userId,
        List<@NotNull @Valid StackElementDTO> outputs,
        Map<String, Double> metrics,
        @Valid ErrorDTO error,
        String startedAt,
        String finishedAt) {

    /** Whether the run has ended (completed, failed or cancelled). */
    public boolean finished() {
        return JobStatuses.isFinal(status);
    }
}
