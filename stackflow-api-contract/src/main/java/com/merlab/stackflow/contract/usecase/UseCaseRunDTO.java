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
import com.merlab.stackflow.contract.scenario.ScenarioRunDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.util.List;
import java.util.Map;

/**
 * One run of a use case ({@code /usecases/{id}/runs}, DA-016, DISENO_GSM §7). Response only. It keeps a copy of the steps
 * and of the configuration, and what came out of every step.
 *
 * <p>The steps run one after the other. If one fails, the run stops: what was calculated before stays, and the later steps
 * are {@code SKIPPED}. If the job is cancelled, runs out of time or is interrupted by a restart of the server, the run gets
 * the final state of the job.</p>
 *
 * <p>Example: {@code {"id":9,"useCaseId":2,"jobId":"0c7d52e1-9a34-4f6b-8e20-b1f7c93a5d48","status":"COMPLETED",
 * "userId":1,"config":{},"steps":[{"step":{"name":"sum","kind":"RPN","operation":"1 2 +"},"status":"COMPLETED",
 * "outputs":[{"type":"SCALAR","value":3.0}],"metrics":{},"startedAt":"2026-12-15T12:00:00Z",
 * "finishedAt":"2026-12-15T12:00:01Z"}],"output":"sum","startedAt":"2026-12-15T12:00:00Z",
 * "finishedAt":"2026-12-15T12:00:01Z"}}</p>
 *
 * @param id         run id
 * @param useCaseId  use case that ran
 * @param jobId      job that ran it, see {@code /jobs/{jobId}}
 * @param status     {@code RUNNING}, {@code COMPLETED}, {@code FAILED} or {@code CANCELLED}
 * @param userId     who started it; {@code null} if that user was deleted
 * @param config     copy of the configuration
 * @param steps      what ran, in order, with the results
 * @param output     name of the step whose result is the result of the use case
 * @param error      why it failed; only when {@code FAILED}
 * @param startedAt  when it started (ISO-8601)
 * @param finishedAt when it ended (ISO-8601); {@code null} until then
 */
public record UseCaseRunDTO(
        @NotNull @Positive Long id,
        @NotNull @Positive Long useCaseId,
        String jobId,
        @NotBlank @Pattern(regexp = ScenarioRunDTO.STATUS_PATTERN) String status,
        @Positive Long userId,
        Map<String, Object> config,
        @NotNull List<@NotNull @Valid UseCaseRunStepDTO> steps,
        String output,
        @Valid ErrorDTO error,
        String startedAt,
        String finishedAt) {

    /** Whether the run has ended (completed, failed or cancelled). */
    public boolean finished() {
        return !"RUNNING".equals(status);
    }
}
