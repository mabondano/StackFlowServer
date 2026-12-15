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
import com.merlab.stackflow.contract.pipeline.PipelineStepDTO;
import com.merlab.stackflow.contract.pipeline.RunDataDTO;
import com.merlab.stackflow.contract.stack.StackElementDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.util.List;
import java.util.Map;

/**
 * One run of a scenario ({@code GET /scenarios/{id}/runs}, DISENO_GSM §5). Response only. It keeps everything that says
 * what ran: the version and a copy of its steps, the configuration and the fingerprints of the data.
 *
 * <p>One job may run many scenarios, so a run has a state of its own. If the job is cancelled, runs out of time or is
 * interrupted by a restart of the server, the run gets the final state of the job. Two runs are compared on
 * {@code outputs} and {@code metrics} ({@code /runs/{a}/compare/{b}}).</p>
 *
 * <p>Example: {@code {"id":17,"scenarioId":5,"jobId":"0c7d52e1-9a34-4f6b-8e20-b1f7c93a5d48","status":"COMPLETED",
 * "userId":1,"projectId":4,"pipelineVersion":3,"revision":"FIXED","steps":[{"kind":"RPN","operation":"norm"}],
 * "config":{"cutoff":0.2},"data":[{"ref":"signal:12",
 * "sha256":"9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08"}],"outputs":[{"type":"SIGNAL",
 * "value":[0.5,0.6]}],"metrics":{},"startedAt":"2026-12-15T12:00:00Z","finishedAt":"2026-12-15T12:00:01Z"}}</p>
 *
 * @param id              run id
 * @param scenarioId      scenario that ran
 * @param jobId           job that ran it, see {@code /jobs/{jobId}}; {@code null} for a run of v1
 * @param status          {@code RUNNING}, {@code COMPLETED}, {@code FAILED} or {@code CANCELLED}
 * @param userId          who started it, or the owner of the schedule; {@code null} if that user was deleted
 * @param projectId       project that ran
 * @param pipelineVersion version that ran
 * @param revision        {@code FIXED}: the version of the scenario; {@code LATEST}: the one in use at that moment
 * @param steps           copy of the steps that ran
 * @param config          copy of the configuration
 * @param data            the data it used, with fingerprints
 * @param outputs         final stack, bottom first; {@code null} until it completes
 * @param metrics         named numbers given by the algorithms
 * @param error           why it failed; only when {@code FAILED}
 * @param startedAt       when it started (ISO-8601)
 * @param finishedAt      when it ended (ISO-8601); {@code null} until then
 */
public record ScenarioRunDTO(
        @NotNull @Positive Long id,
        @NotNull @Positive Long scenarioId,
        String jobId,
        @NotBlank @Pattern(regexp = STATUS_PATTERN) String status,
        @Positive Long userId,
        @Positive Long projectId,
        @Min(1) Integer pipelineVersion,
        @Pattern(regexp = ScenarioRunRequestDTO.REVISION_PATTERN) String revision,
        List<@NotNull @Valid PipelineStepDTO> steps,
        Map<String, Object> config,
        List<@NotNull @Valid RunDataDTO> data,
        List<@NotNull @Valid StackElementDTO> outputs,
        Map<String, Double> metrics,
        @Valid ErrorDTO error,
        String startedAt,
        String finishedAt) {

    /** The states of a run. It is recorded when it starts, so none is waiting. */
    public static final String STATUS_PATTERN = "RUNNING|COMPLETED|FAILED|CANCELLED";

    /** Whether the run has ended (completed, failed or cancelled). */
    public boolean finished() {
        return !"RUNNING".equals(status);
    }
}
